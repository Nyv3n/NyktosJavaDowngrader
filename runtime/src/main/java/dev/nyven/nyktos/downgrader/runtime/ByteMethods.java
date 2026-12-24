package dev.nyven.nyktos.downgrader.runtime;

/** Replacements for {@link Byte}. */
@Replaces("java.lang.Byte")
public final class ByteMethods {

    private ByteMethods() {
    }

    public static int compareUnsigned(byte a, byte b) {
        return Byte.toUnsignedInt(a) - Byte.toUnsignedInt(b);
    }
}
