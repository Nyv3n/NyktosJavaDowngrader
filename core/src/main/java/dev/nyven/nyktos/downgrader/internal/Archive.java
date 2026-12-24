package dev.nyven.nyktos.downgrader.internal;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/** Reads and writes jars and folders. */
final class Archive {

    /** A file, or a folder if the path ends with a slash. */
    record Entry(String path, byte[] content) {

        boolean isFolder() {
            return path.endsWith("/");
        }
    }

    /** The same for every entry, so that the same input always gives the same jar. */
    private static final LocalDateTime ENTRY_TIME = LocalDateTime.of(1980, 2, 1, 0, 0);

    private Archive() {
    }

    static List<Entry> read(Path source) throws IOException {
        if (Files.isDirectory(source)) {
            return readFolder(source);
        }
        try (InputStream content = Files.newInputStream(source)) {
            List<Entry> entries = readJar(content);
            if (entries.isEmpty()) {
                throw new ZipException("Not a jar, or an empty one: " + source);
            }
            return entries;
        }
    }

    static List<Entry> readJar(byte[] content) throws IOException {
        return readJar(new ByteArrayInputStream(content));
    }

    private static List<Entry> readJar(InputStream content) throws IOException {
        List<Entry> entries = new ArrayList<>();
        ZipInputStream jar = new ZipInputStream(content);
        for (ZipEntry entry = jar.getNextEntry(); entry != null; entry = jar.getNextEntry()) {
            entries.add(new Entry(entry.getName(), jar.readAllBytes()));
        }
        return entries;
    }

    private static List<Entry> readFolder(Path folder) throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(folder)) {
            files = walk.filter(file -> !file.equals(folder)).toList();
        }
        List<Entry> entries = new ArrayList<>();
        for (Path file : files) {
            String path = folder.relativize(file).toString().replace('\\', '/');
            entries.add(Files.isDirectory(file)
                    ? new Entry(path + '/', new byte[0])
                    : new Entry(path, Files.readAllBytes(file)));
        }
        // The order in which a file system lists files is not fixed.
        entries.sort((a, b) -> a.path().compareTo(b.path()));
        return entries;
    }

    static void writeJar(Path target, List<Entry> entries) throws IOException {
        createParent(target);
        try (ZipOutputStream jar = new ZipOutputStream(Files.newOutputStream(target))) {
            for (Entry entry : entries) {
                ZipEntry zipEntry = new ZipEntry(entry.path());
                zipEntry.setTimeLocal(ENTRY_TIME);
                jar.putNextEntry(zipEntry);
                jar.write(entry.content());
            }
        }
    }

    static void writeFolder(Path target, List<Entry> entries) throws IOException {
        Files.createDirectories(target);
        for (Entry entry : entries) {
            Path file = target.resolve(entry.path());
            if (entry.isFolder()) {
                Files.createDirectories(file);
            } else {
                createParent(file);
                Files.write(file, entry.content());
            }
        }
    }

    private static void createParent(Path file) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
    }
}
