package dev.nyven.nyktos.downgrader.internal;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** The libraries the input uses, as the target release sees them. */
final class ClassPath implements Closeable {

    private final int release;
    private final List<Path> folders = new ArrayList<>();
    private final List<ZipFile> jars = new ArrayList<>();

    ClassPath(List<Path> entries, int release) throws IOException {
        this.release = release;
        try {
            for (Path entry : entries) {
                if (Files.isDirectory(entry)) {
                    folders.add(entry);
                } else if (Files.exists(entry)) {
                    jars.add(new ZipFile(entry.toFile()));
                } else {
                    throw new NoSuchFileException(entry.toString());
                }
            }
        } catch (IOException e) {
            close();
            throw e;
        }
    }

    /** Returns the class, or {@code null} if there is none. */
    ClassInfo find(String name) throws IOException {
        String path = name + ".class";
        for (Path folder : folders) {
            Path file = folder.resolve(path);
            if (Files.isRegularFile(file)) {
                return ClassInfo.read(Files.readAllBytes(file));
            }
        }
        for (ZipFile jar : jars) {
            ZipEntry entry = findEntry(jar, path);
            if (entry != null) {
                try (InputStream content = jar.getInputStream(entry)) {
                    return ClassInfo.read(content.readAllBytes());
                }
            }
        }
        return null;
    }

    private ZipEntry findEntry(ZipFile jar, String path) {
        for (int version = release; version >= VersionFolder.FIRST; version--) {
            ZipEntry entry = jar.getEntry(VersionFolder.PREFIX + version + '/' + path);
            if (entry != null) {
                return entry;
            }
        }
        return jar.getEntry(path);
    }

    @Override
    public void close() throws IOException {
        for (ZipFile jar : jars) {
            jar.close();
        }
    }
}
