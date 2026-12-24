package dev.nyven.nyktos.downgrader.runtime;

/** Replacements for {@link StringBuffer}. */
@Replaces("java.lang.StringBuffer")
public final class StringBufferMethods {

    private StringBufferMethods() {
    }

    public static StringBuffer repeat(StringBuffer self, int codePoint, int count) {
        checkCount(count);
        return count == 0 ? self : repeat(self, new String(Character.toChars(codePoint)), count);
    }

    public static StringBuffer repeat(StringBuffer self, CharSequence text, int count) {
        checkCount(count);
        String repeated = String.valueOf(text); // a copy, because the text can be the builder itself
        for (int i = 0; i < count; i++) {
            self.append(repeated);
        }
        return self;
    }

    public static int compareTo(StringBuffer self, StringBuffer other) {
        return CharSequenceMethods.compare(self, other);
    }

    static void checkCount(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("count is negative: " + count);
        }
    }
}
