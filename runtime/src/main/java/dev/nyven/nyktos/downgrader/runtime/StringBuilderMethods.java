package dev.nyven.nyktos.downgrader.runtime;

/** Replacements for {@link StringBuilder}. */
@Replaces("java.lang.StringBuilder")
public final class StringBuilderMethods {

    private StringBuilderMethods() {
    }

    public static StringBuilder repeat(StringBuilder self, int codePoint, int count) {
        checkCount(count);
        return count == 0 ? self : repeat(self, new String(Character.toChars(codePoint)), count);
    }

    public static StringBuilder repeat(StringBuilder self, CharSequence text, int count) {
        checkCount(count);
        String repeated = String.valueOf(text); // a copy, because the text can be the builder itself
        for (int i = 0; i < count; i++) {
            self.append(repeated);
        }
        return self;
    }

    public static int compareTo(StringBuilder self, StringBuilder other) {
        return CharSequenceMethods.compare(self, other);
    }

    static void checkCount(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("count is negative: " + count);
        }
    }
}
