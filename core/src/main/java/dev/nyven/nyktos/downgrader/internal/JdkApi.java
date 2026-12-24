package dev.nyven.nyktos.downgrader.internal;

import org.objectweb.asm.Opcodes;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.lang.module.ModuleDescriptor;
import java.lang.module.ModuleFinder;
import java.lang.module.ModuleReader;
import java.lang.module.ModuleReference;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * The public API of the JDK releases, without preview APIs.
 *
 * <p>Older releases come from {@code lib/ct.sym} of the running JDK, the file behind
 * {@code javac --release}. Its entries are named {@code <releases>/<module>/<class>.sig}, with one
 * letter or digit per release: {@code 9} is Java 9, {@code A} is Java 10, {@code B} is Java 11. The
 * running release is not in that file and is read from the modules.
 */
final class JdkApi implements Closeable {

    private static final int RUNNING = Runtime.version().feature();

    private final ZipFile signatures;
    private final Map<Integer, Map<String, ZipEntry>> entriesByRelease = new HashMap<>();
    private final Map<Integer, Set<String>> modulesByRelease = new HashMap<>();
    private final Map<String, ModuleReference> exportedPackages = new HashMap<>();
    private final Map<String, ModuleReader> readers = new HashMap<>();

    JdkApi() throws IOException {
        Path file = Path.of(System.getProperty("java.home"), "lib", "ct.sym");
        if (!Files.exists(file)) {
            throw new IOException("A full JDK is needed to run the downgrader, " + file + " is missing");
        }
        signatures = new ZipFile(file.toFile());
        Set<String> modules = new HashSet<>();
        for (ModuleReference module : ModuleFinder.ofSystem().findAll()) {
            modules.add(module.descriptor().name());
            for (ModuleDescriptor.Exports exports : module.descriptor().exports()) {
                if (!exports.isQualified()) {
                    exportedPackages.put(exports.source().replace('.', '/'), module);
                }
            }
        }
        modulesByRelease.put(RUNNING, modules);
    }

    /** Returns the class with its public and protected members, or {@code null} if there is none. */
    ClassInfo find(int release, String name) throws IOException {
        byte[] content = release == RUNNING ? readRunning(name) : readSignature(release, name);
        if (content == null) {
            return null;
        }
        ClassInfo info = ClassInfo.read(content);
        info.members().values().removeIf(access -> (access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) == 0);
        return info.preview() ? null : info;
    }

    /** Returns the classes of a module of the running release, sorted by name. */
    List<String> newestClasses(String module, String start) throws IOException {
        try (ModuleReader reader = ModuleFinder.ofSystem().find(module).orElseThrow().open()) {
            return reader.list()
                    .filter(path -> path.startsWith(start) && path.endsWith(".class"))
                    .map(path -> path.substring(0, path.length() - ".class".length()))
                    .sorted().toList();
        }
    }

    boolean hasModule(int release, String module) {
        entries(release);
        return modulesByRelease.get(release).contains(module);
    }

    private byte[] readRunning(String name) throws IOException {
        ModuleReference module = exportedPackages.get(name.substring(0, Math.max(0, name.lastIndexOf('/'))));
        if (module == null) {
            return null;
        }
        String moduleName = module.descriptor().name();
        ModuleReader reader = readers.get(moduleName);
        if (reader == null) {
            reader = module.open();
            readers.put(moduleName, reader);
        }
        try (InputStream content = reader.open(name + ".class").orElse(null)) {
            return content == null ? null : content.readAllBytes();
        }
    }

    private byte[] readSignature(int release, String name) throws IOException {
        ZipEntry entry = entries(release).get(name);
        if (entry == null) {
            return null;
        }
        try (InputStream content = signatures.getInputStream(entry)) {
            return content.readAllBytes();
        }
    }

    private Map<String, ZipEntry> entries(int release) {
        return entriesByRelease.computeIfAbsent(release, this::readIndex);
    }

    private Map<String, ZipEntry> readIndex(int release) {
        Map<String, ZipEntry> index = new HashMap<>();
        if (release == RUNNING) {
            return index;
        }
        char code = Character.toUpperCase(Character.forDigit(release, Character.MAX_RADIX));
        Set<String> modules = new HashSet<>();
        Enumeration<? extends ZipEntry> entries = signatures.entries();
        while (entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();
            String path = entry.getName();
            int module = path.indexOf('/') + 1;
            int type = path.indexOf('/', module) + 1;
            if (type > 0 && path.endsWith(".sig") && path.substring(0, module).indexOf(code) >= 0) {
                modules.add(path.substring(module, type - 1));
                index.put(path.substring(type, path.length() - ".sig".length()), entry);
            }
        }
        modulesByRelease.put(release, modules);
        return index;
    }

    @Override
    public void close() throws IOException {
        for (ModuleReader reader : readers.values()) {
            reader.close();
        }
        signatures.close();
    }
}
