package dev.nyven.nyktos.downgrader.internal;

import dev.nyven.nyktos.downgrader.JavaTarget;
import dev.nyven.nyktos.downgrader.Problem;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/** One run of the downgrader: reads the input, checks and converts it, and writes the output. */
public final class Conversion {

    private static final int NEWEST_RELEASE = 21;
    private static final int CLASS_FILE_MAGIC = 0xCAFEBABE;
    private static final int PREVIEW_MINOR_VERSION = 0xFFFF;

    private final JavaTarget target;
    private final List<Problem> problems = new ArrayList<>();

    private Conversion(JavaTarget target) {
        this.target = target;
    }

    /**
     * Converts a jar or folder.
     *
     * @param input     the jar or folder to convert
     * @param output    the jar or folder to write
     * @param target    the Java version the result runs on
     * @param classPath the libraries the input uses
     * @return the problems. If there are any, nothing was written.
     * @throws IOException if a file cannot be read or written
     */
    public static List<Problem> run(Path input, Path output, JavaTarget target, List<Path> classPath)
            throws IOException {
        checkOutput(input, output);
        Conversion conversion = new Conversion(target);
        List<Archive.Entry> converted = conversion.convert(Archive.read(input), classPath);
        if (conversion.problems.isEmpty()) {
            if (Files.isDirectory(input)) {
                Archive.writeFolder(output, converted);
            } else {
                Archive.writeJar(output, converted);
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

    private List<Archive.Entry> convert(List<Archive.Entry> input, List<Path> classPath) throws IOException {
        // The target ignores version folders of newer releases, so their classes are not needed.
        List<Archive.Entry> entries = input.stream()
                .filter(entry -> VersionFolder.of(entry.path()) <= target.release())
                .toList();
        Map<String, ClassInfo> classes = readClasses(entries);
        List<Archive.Entry> converted = new ArrayList<>();
        try (JdkApi jdk = new JdkApi(); ClassPath libraries = new ClassPath(classPath, target.release())) {
            ClassChecker checker = new ClassChecker(target,
                    new Availability(jdk, target.release(), NEWEST_RELEASE, classes, libraries));
            for (Archive.Entry entry : entries) {
                converted.add(isClass(entry) ? convertClass(entry, checker) : entry);
                checkFile(entry);
            }
            problems.addAll(checker.problems());
        }
        return converted;
    }

    /** A class in a version folder replaces the class of the same name in the lower ones. */
    private static Map<String, ClassInfo> readClasses(List<Archive.Entry> entries) {
        Map<String, ClassInfo> classes = new HashMap<>();
        entries.stream()
                .filter(Conversion::isClass)
                .sorted(Comparator.comparingInt(entry -> VersionFolder.of(entry.path())))
                .forEach(entry -> {
                    try {
                        ClassInfo info = ClassInfo.read(entry.content());
                        classes.put(info.name(), info);
                    } catch (RuntimeException e) {
                        // Not a readable class. convertClass reports it.
                    }
                });
        return classes;
    }

    private Archive.Entry convertClass(Archive.Entry entry, ClassChecker checker) throws IOException {
        String refusal = checkVersion(entry.content());
        if (refusal != null) {
            report(entry, refusal);
            return entry;
        }
        ClassReader reader;
        ClassNode node = new ClassNode();
        try {
            reader = new ClassReader(entry.content());
            reader.accept(node, 0);
        } catch (RuntimeException e) {
            report(entry, "damaged class file");
            return entry;
        }
        checker.check(node);
        if (majorVersion(entry.content()) <= target.classVersion()) {
            return entry;
        }
        node.version = target.classVersion();
        // Keeps the constant pool, because attributes that ASM does not know point into it.
        ClassWriter writer = new ClassWriter(reader, 0);
        node.accept(writer);
        return new Archive.Entry(entry.path(), writer.toByteArray());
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
