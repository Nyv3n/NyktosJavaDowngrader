package dev.nyven.nyktos.downgrader.runtime;

/** Replacements for {@link Long}. */
@Replaces("java.lang.Long")
public final class LongMethods {

    private LongMethods() {
    }

    public static long parseLong(CharSequence text, int start, int end, int radix) {
        return Long.parseLong(IntegerMethods.part(text, start, end), radix);
    }

    public static long parseUnsignedLong(CharSequence text, int start, int end, int radix) {
        return Long.parseUnsignedLong(IntegerMethods.part(text, start, end), radix);
    }

    public static long compress(long value, long mask) {
        long result = 0;
        int position = 0;
        for (long bits = mask; bits != 0; bits &= bits - 1) {
            if ((value & Long.lowestOneBit(bits)) != 0) {
                result |= 1L << position;
            }
            position++;
        }
        return result;
    }

    public static long expand(long value, long mask) {
        long result = 0;
        int position = 0;
        for (long bits = mask; bits != 0; bits &= bits - 1) {
            if ((value >>> position & 1) != 0) {
                result |= Long.lowestOneBit(bits);
            }
            position++;
        }
        return result;
    }
}
