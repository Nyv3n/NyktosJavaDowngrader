package dev.nyven.nyktos.downgrader.runtime;

/** Replacements for {@link Character}. */
@Replaces("java.lang.Character")
public final class CharacterMethods {

    private CharacterMethods() {
    }

    public static String toString(int codePoint) {
        return new String(Character.toChars(codePoint));
    }
}
