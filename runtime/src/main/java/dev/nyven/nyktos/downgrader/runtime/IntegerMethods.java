package dev.nyven.nyktos.downgrader.runtime;

/** Replacements for {@link Integer}. */
@Replaces("java.lang.Integer")
public final class IntegerMethods {

    private IntegerMethods() {
    }

    public static int parseInt(CharSequence text, int start, int end, int radix) {
        return Integer.parseInt(part(text, start, end), radix);
    }

    public static int parseUnsignedInt(CharSequence text, int start, int end, int radix) {
        return Integer.parseUnsignedInt(part(text, start, end), radix);
    }

    public static int compress(int value, int mask) {
        int result = 0;
        int position = 0;
        for (int bits = mask; bits != 0; bits &= bits - 1) {
            if ((value & Integer.lowestOneBit(bits)) != 0) {
                result |= 1 << position;
            }
            position++;
        }
        return result;
    }

    public static int expand(int value, int mask) {
        int result = 0;
        int position = 0;
        for (int bits = mask; bits != 0; bits &= bits - 1) {
            if ((value >>> position & 1) != 0) {
                result |= Integer.lowestOneBit(bits);
            }
            position++;
        }
        return result;
    }

    static String part(CharSequence text, int start, int end) {
        if (start < 0 || start > end || end > text.length()) {
            throw new IndexOutOfBoundsException();
        }
        return text.subSequence(start, end).toString();
    }
}
