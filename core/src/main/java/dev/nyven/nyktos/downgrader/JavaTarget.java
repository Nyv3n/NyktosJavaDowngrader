package dev.nyven.nyktos.downgrader;

/** A supported target version. */
public enum JavaTarget {
    /** Java 8. */
    JAVA_8(8),
    /** Java 11. */
    JAVA_11(11),
    /** Java 16. */
    JAVA_16(16),
    /** Java 17. */
    JAVA_17(17);

    private final int release;

    JavaTarget(int release) {
        this.release = release;
    }

    /**
     * Finds a target by its Java version.
     *
     * @param release the Java version, e.g. 11
     * @return the target
     * @throws IllegalArgumentException if the version is not supported
     */
    public static JavaTarget of(int release) {
        for (JavaTarget target : values()) {
            if (target.release == release) {
                return target;
            }
        }
        throw new IllegalArgumentException("Java " + release + " is not a target");
    }

    /** {@return the Java version, e.g. 11} */
    public int release() {
        return release;
    }

    /** {@return the major class file version, e.g. 55} */
    public int classVersion() {
        return release + 44;
    }
}
