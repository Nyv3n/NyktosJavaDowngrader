package dev.nyven.nyktos.downgrader;

/** A Java version that classes can be converted to. */
public enum JavaTarget {
    /** Java 8, class version 52. */
    JAVA_8(8),
    /** Java 11, class version 55. */
    JAVA_11(11),
    /** Java 16, class version 60. */
    JAVA_16(16),
    /** Java 17, class version 61. */
    JAVA_17(17);

    private final int release;

    JavaTarget(int release) {
        this.release = release;
    }

    /**
     * Finds the target for a Java version.
     *
     * @param release the Java version, such as 11
     * @return the target
     * @throws IllegalArgumentException if this version is not a target
     */
    public static JavaTarget of(int release) {
        for (JavaTarget target : values()) {
            if (target.release == release) {
                return target;
            }
        }
        throw new IllegalArgumentException("Java " + release + " is not a target");
    }

    /**
     * Returns the Java version.
     *
     * @return the Java version, such as 11
     */
    public int release() {
        return release;
    }

    /**
     * Returns the class file version.
     *
     * @return the major version, such as 55
     */
    public int classVersion() {
        return release + 44;
    }
}
