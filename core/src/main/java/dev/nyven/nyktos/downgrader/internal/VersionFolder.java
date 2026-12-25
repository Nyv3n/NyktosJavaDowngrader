package dev.nyven.nyktos.downgrader.internal;

/** The version folders of multi-release jars, e.g. {@code META-INF/versions/17/}. */
final class VersionFolder {

    static final String PREFIX = "META-INF/versions/";
    static final int FIRST = 9;

    private VersionFolder() {
    }

    /** Returns the version of a path, or 0 outside a version folder. */
    static int of(String path) {
        if (!path.startsWith(PREFIX)) {
            return 0;
        }
        int end = path.indexOf('/', PREFIX.length());
        String version = path.substring(PREFIX.length(), end < 0 ? path.length() : end);
        return version.matches("[0-9]{1,4}") ? Integer.parseInt(version) : 0;
    }
}
