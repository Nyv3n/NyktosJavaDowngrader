package dev.nyven.nyktos.downgrader.runtime;

import java.nio.charset.Charset;
import java.nio.charset.IllegalCharsetNameException;
import java.nio.charset.UnsupportedCharsetException;

/** Replacements for {@link Charset}. */
@Replaces("java.nio.charset.Charset")
public final class CharsetMethods {

    private CharsetMethods() {
    }

    public static Charset forName(String name, Charset fallback) {
        try {
            return Charset.forName(name);
        } catch (IllegalCharsetNameException | UnsupportedCharsetException e) {
            return fallback;
        }
    }
}
