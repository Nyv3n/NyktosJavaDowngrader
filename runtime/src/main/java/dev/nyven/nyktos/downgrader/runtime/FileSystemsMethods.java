package dev.nyven.nyktos.downgrader.runtime;

import java.io.IOException;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.ProviderNotFoundException;
import java.nio.file.spi.FileSystemProvider;
import java.util.Collections;
import java.util.Map;

/** Replacements for {@link FileSystems}. */
@Replaces("java.nio.file.FileSystems")
public final class FileSystemsMethods {

    private FileSystemsMethods() {
    }

    public static FileSystem newFileSystem(Path path) throws IOException {
        return newFileSystem(path, Collections.emptyMap());
    }

    public static FileSystem newFileSystem(Path path, Map<String, ?> environment) throws IOException {
        java.util.Objects.requireNonNull(path);
        for (FileSystemProvider provider : FileSystemProvider.installedProviders()) {
            try {
                return provider.newFileSystem(path, environment);
            } catch (UnsupportedOperationException e) {
                // This provider does not know the file type. Ask the next one.
            }
        }
        throw new ProviderNotFoundException("Provider not found");
    }
}
