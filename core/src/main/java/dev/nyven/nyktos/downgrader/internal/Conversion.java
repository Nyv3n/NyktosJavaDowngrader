package dev.nyven.nyktos.downgrader.internal;

import dev.nyven.nyktos.downgrader.JavaTarget;
import dev.nyven.nyktos.downgrader.Problem;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** One run of the downgrader: reads the input, checks and converts it, and writes the output. */
public final class Conversion {

    static final int NEWEST_RELEASE = 21;
    private static final int CLASS_FILE_MAGIC = 0xCAFEBABE;
    private static final int PREVIEW_MINOR_VERSION = 0xFFFF;

    private static final String LIST_FILE = "META-INF/nyktos-replacements.txt";

    private final Settings settings;
    private final JavaTarget target;
    private final List<Problem> problems = new ArrayList<>();

    private Conversion(Settings settings) {
        this.settings = settings;
        target = settings.target();
    }

    /**
     * Converts a jar or folder.
     *
     * @param settings what to convert and how
     * @return the problems. If there are any, nothing was written.
     * @throws IOException if a file cannot be read or written
     */
    public static List<Problem> run(Settings settings) throws IOException {
        checkOutput(settings.input(), settings.output());
        Conversion conversion = new Conversion(settings);
        List<Archive.Entry> converted = conversion.convert(Archive.read(settings.input()));
        if (conversion.problems.isEmpty()) {
            if (Files.isDirectory(settings.input())) {
                Archive.writeFolder(settings.output(), converted);
            } else {
                Archive.writeJar(settings.output(), converted);
            }
        }
        return conversion.problems;
    }

    private static void checkOutput(Path input, Path output) throws IOException {
        if (!Files.exists(output)) {
            return;
        }
        if (Files.isSameFile(input, output)) {
            throw new IllegalArgumentException("Input and output are the same: " + output);
        }
        if (Files.isDirectory(input) != Files.isDirectory(output)) {
            throw new IllegalArgumentException("Input and output must both be a jar or both be a folder: " + output);
        }
        if (Files.isDirectory(output)) {
            try (Stream<Path> files = Files.list(output)) {
                if (files.findAny().isPresent()) {
                    throw new IllegalArgumentException("The output folder is not empty: " + output);
                }
            }
        }
    }

    private List<Archive.Entry> convert(List<Archive.Entry> input) throws IOException {
        // The target ignores version folders of newer releases, so their classes are not needed.
        List<Archive.Entry> entries = input.stream()
                .filter(entry -> VersionFolder.of(entry.path()) <= target.release())
                .filter(entry -> target.release() >= VersionFolder.FIRST
                        || !entry.path().equals("module-info.class"))
                .toList();
        for (Archive.Entry entry : entries) {
            checkFile(entry);
        }
        List<Path> classPath = new ArrayList<>(settings.classPath());
        if (settings.sharedReplacements() != null) {
            classPath.add(settings.sharedReplacements());
        }
        try (JdkApi jdk = new JdkApi(); ClassPath libraries = new ClassPath(classPath, target.release())) {
            Replacements replacements = new Replacements(replacementPackage(), readSharedReplacements());
            List<Archive.Entry> converted = convertClasses(entries, jdk, libraries, replacements);
            return converted;
        }
    }

    private List<Archive.Entry> convertClasses(List<Archive.Entry> entries, JdkApi jdk, ClassPath libraries,
                                               Replacements replacements) throws IOException {
        Map<Archive.Entry, ClassNode> nodes = readClasses(entries);
        convertLanguageFeatures(nodes);
        Availability availability = new Availability(jdk, target.release(), NEWEST_RELEASE, describe(nodes),
                libraries, replacements, settings.virtualThreadsAsPlatformThreads());
        ClassChecker checker = new ClassChecker(availability, replacements);
        LibraryCalls calls = new LibraryCalls(availability, replacements);
        List<ClassNode> users = new ArrayList<>();
        List<Archive.Entry> converted = new ArrayList<>();
        for (Archive.Entry entry : entries) {
            ClassNode node = nodes.get(entry);
            converted.add(node == null ? entry
                    : convertClass(entry, node, checker, calls, availability.typeNames(), users));
        }
        problems.addAll(checker.problems());
        if (problems.isEmpty()) {
            addReplacements(converted, new ReplacementCopier(replacements).copy(users));
        }
        if (problems.isEmpty()) {
            verify(converted, jdk, name -> availability.converted(libraries.find(name)));
        }
        return converted;
    }

    private void convertLanguageFeatures(Map<Archive.Entry, ClassNode> nodes) {
        NestedAccess nestedAccess = new NestedAccess(describe(nodes));
        nodes.values().forEach(nestedAccess::collect);
        LanguageFeatures features = new LanguageFeatures(target, nestedAccess);
        nodes.forEach((entry, node) -> {
            if (isNewer(entry)) {
                features.convert(node);
            }
        });
    }

    private boolean isNewer(Archive.Entry entry) {
        return majorVersion(entry.content()) > target.classVersion();
    }

    /** Converts a class and adds it to {@code users} if it uses replacements. */
    private Archive.Entry convertClass(Archive.Entry entry, ClassNode node, ClassChecker checker,
                                       LibraryCalls calls, Remapper typeNames, List<ClassNode> users)
            throws IOException {
        boolean needsReplacement = checker.check(node);
        if (!checker.problems().isEmpty() || !isNewer(entry) && !needsReplacement) {
            return entry;
        }
        ClassNode result = node;
        if (needsReplacement) {
            calls.convert(node);
            result = new ClassNode();
            node.accept(new ClassRemapper(result, typeNames));
            users.add(result);
        }
        result.version = Math.min(result.version, target.classVersion());
        // Attributes that ASM does not know point into the constant pool, so it must stay the same then.
        ClassWriter writer = new ClassWriter(hasUnknownAttributes(result) ? new ClassReader(entry.content()) : null,
                ClassWriter.COMPUTE_MAXS);
        result.accept(writer);
        return new Archive.Entry(entry.path(), writer.toByteArray());
    }

    private static boolean hasUnknownAttributes(ClassNode node) {
        return node.attrs != null || node.methods.stream().anyMatch(method -> method.attrs != null)
                || node.fields.stream().anyMatch(field -> field.attrs != null);
    }

    private void addReplacements(List<Archive.Entry> converted, List<ClassNode> replacements) {
        if (replacements.isEmpty()) {
            return;
        }
        if (settings.replacementPackage() == null) {
            problems.add(new Problem("replacements", null, null, 0, replacements.size()
                    + " replacement classes are needed, set a package for them"));
            return;
        }
        Set<String> paths = converted.stream().map(Archive.Entry::path).collect(Collectors.toSet());
        StringBuilder names = new StringBuilder();
        for (ClassNode node : replacements) {
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            node.accept(writer);
            String path = node.name + ".class";
            if (paths.contains(path)) {
                problems.add(new Problem(path, null, null, 0,
                        "the input already has a class in the package for the replacements"));
            }
            converted.add(new Archive.Entry(path, writer.toByteArray()));
            names.append(node.name).append('\n');
        }
        converted.removeIf(entry -> entry.path().equals(LIST_FILE));
        converted.add(new Archive.Entry(LIST_FILE, names.toString().getBytes(StandardCharsets.UTF_8)));
    }

    /** Checks the result against the target, this time without any replacements. */
    private void verify(List<Archive.Entry> converted, JdkApi jdk, ClassSource libraries) throws IOException {
        Map<Archive.Entry, ClassNode> nodes = readClasses(converted);
        Availability availability = new Availability(jdk, target.release(), NEWEST_RELEASE, describe(nodes),
                libraries, null, false);
        ClassChecker checker = new ClassChecker(availability, null);
        for (ClassNode node : nodes.values()) {
            checker.check(node);
        }
        problems.addAll(checker.problems());
    }

    private String replacementPackage() {
        String name = settings.replacementPackage();
        return name == null ? "replacements" : name.replace('.', '/');
    }

    /** Returns the types another converted jar has as replacements: full name by simple name. */
    private Map<String, String> readSharedReplacements() throws IOException {
        Map<String, String> shared = new HashMap<>();
        if (settings.sharedReplacements() == null) {
            return shared;
        }
        for (Archive.Entry entry : Archive.read(settings.sharedReplacements())) {
            if (entry.path().equals(LIST_FILE)) {
                new String(entry.content(), StandardCharsets.UTF_8).lines()
                        .forEach(name -> shared.put(name.substring(name.lastIndexOf('/') + 1), name));
            }
        }
        // Only types must be the same in both jars. The other classes hold nothing but static methods.
        shared.keySet().retainAll(Replacements.typeClasses());
        return shared;
    }

    /** Reads all classes. A class that cannot be read is a problem and is left out. */
    private Map<Archive.Entry, ClassNode> readClasses(List<Archive.Entry> entries) {
        Map<Archive.Entry, ClassNode> nodes = new LinkedHashMap<>();
        for (Archive.Entry entry : entries) {
            if (!isClass(entry)) {
                continue;
            }
            String refusal = checkVersion(entry.content());
            if (refusal == null) {
                try {
                    ClassNode node = new ClassNode();
                    new ClassReader(entry.content()).accept(node, 0);
                    nodes.put(entry, node);
                } catch (RuntimeException e) {
                    refusal = "damaged class file";
                }
            }
            if (refusal != null) {
                report(entry, refusal);
            }
        }
        return nodes;
    }

    /** A class in a version folder replaces the class of the same name in the lower ones. */
    private static Map<String, ClassInfo> describe(Map<Archive.Entry, ClassNode> nodes) {
        Map<String, ClassInfo> classes = new HashMap<>();
        nodes.entrySet().stream()
                .sorted(Comparator.comparingInt(node -> VersionFolder.of(node.getKey().path())))
                .map(node -> ClassInfo.of(node.getValue()))
                .forEach(info -> classes.put(info.name(), info));
        return classes;
    }

    /** Returns why a class file is not accepted, or {@code null} if it is. */
    private static String checkVersion(byte[] content) {
        if (!isClassFile(content)) {
            return "not a class file";
        }
        int release = majorVersion(content) - 44;
        if (release > NEWEST_RELEASE) {
            return "compiled for Java " + release + ", the newest supported version is " + NEWEST_RELEASE;
        }
        int minorVersion = ByteBuffer.wrap(content).getShort(4) & 0xFFFF;
        if (minorVersion == PREVIEW_MINOR_VERSION) {
            return "compiled with preview features of Java " + release;
        }
        return null;
    }

    private void checkFile(Archive.Entry entry) throws IOException {
        String path = entry.path().toUpperCase(Locale.ROOT);
        if (path.matches("META-INF/[^/]+\\.SF")) {
            report(entry, "the jar is signed, a converted jar would have an invalid signature");
        }
        if (path.endsWith(".JAR")) {
            String tooNew = findNewerClass(entry);
            if (tooNew != null) {
                report(entry, "this jar must be converted first, " + tooNew + " is newer than Java "
                        + target.release());
            }
        }
    }

    /** Returns the path of the first class in a nested jar that is newer than the target, or {@code null}. */
    private String findNewerClass(Archive.Entry jar) throws IOException {
        for (Archive.Entry entry : Archive.readJar(jar.content())) {
            if (VersionFolder.of(entry.path()) > target.release()) {
                continue;
            }
            if (isClass(entry) && isClassFile(entry.content())
                    && majorVersion(entry.content()) > target.classVersion()) {
                return entry.path();
            }
            if (entry.path().toLowerCase(Locale.ROOT).endsWith(".jar")) {
                String nested = findNewerClass(entry);
                if (nested != null) {
                    return entry.path() + '/' + nested;
                }
            }
        }
        return null;
    }

    private void report(Archive.Entry entry, String message) {
        problems.add(new Problem(entry.path(), null, null, 0, message));
    }

    private static boolean isClass(Archive.Entry entry) {
        return entry.path().endsWith(".class");
    }

    private static boolean isClassFile(byte[] content) {
        return content.length > 8 && ByteBuffer.wrap(content).getInt(0) == CLASS_FILE_MAGIC;
    }

    private static int majorVersion(byte[] content) {
        return ByteBuffer.wrap(content).getShort(6) & 0xFFFF;
    }
}
