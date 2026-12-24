package dev.nyven.nyktos.downgrader.runtime;

import java.net.URI;
import java.nio.file.Path;
import java.nio.file.Paths;

/** Replacements for {@link Path}. */
@Replaces("java.nio.file.Path")
public final class PathMethods {

    private PathMethods() {
    }

    public static Path of(String first, String... more) {
        return Paths.get(first, more);
    }

    public static Path of(URI uri) {
        return Paths.get(uri);
    }
}
