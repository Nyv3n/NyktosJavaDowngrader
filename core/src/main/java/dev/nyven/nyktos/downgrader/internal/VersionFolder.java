package dev.nyven.nyktos.downgrader.internal;

/** The folders of a multi-release jar, such as {@code META-INF/versions/17/}. */
final class VersionFolder {

    static final String PREFIX = "META-INF/versions/";
    static final int FIRST = 9;

    private VersionFolder() {
    }

    /** Returns the version of the folder a path is in, or 0 if it is in none. */
    static int of(String path) {
        if (!path.startsWith(PREFIX)) {
            return 0;
        }
        int end = path.indexOf('/', PREFIX.length());
        String version = path.substring(PREFIX.length(), end < 0 ? path.length() : end);
        return version.matches("[0-9]{1,4}") ? Integer.parseInt(version) : 0;
    }
}
