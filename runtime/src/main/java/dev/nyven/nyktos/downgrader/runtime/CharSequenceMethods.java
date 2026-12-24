package dev.nyven.nyktos.downgrader.runtime;

/** Replacements for {@link CharSequence}. */
@Replaces("java.lang.CharSequence")
public final class CharSequenceMethods {

    private CharSequenceMethods() {
    }

    public static boolean isEmpty(CharSequence self) {
        return self.length() == 0;
    }

    public static int compare(CharSequence a, CharSequence b) {
        int length = Math.min(a.length(), b.length());
        for (int i = 0; i < length; i++) {
            if (a.charAt(i) != b.charAt(i)) {
                return a.charAt(i) - b.charAt(i);
            }
        }
        return a.length() - b.length();
    }
}
