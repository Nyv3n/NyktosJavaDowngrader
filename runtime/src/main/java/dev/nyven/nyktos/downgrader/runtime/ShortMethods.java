package dev.nyven.nyktos.downgrader.runtime;

/** Replacements for {@link Short}. */
@Replaces("java.lang.Short")
public final class ShortMethods {

    private ShortMethods() {
    }

    public static int compareUnsigned(short a, short b) {
        return Short.toUnsignedInt(a) - Short.toUnsignedInt(b);
    }
}
