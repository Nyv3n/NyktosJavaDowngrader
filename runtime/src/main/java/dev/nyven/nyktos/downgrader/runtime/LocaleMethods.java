package dev.nyven.nyktos.downgrader.runtime;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Stream;

/** Replacements for {@link Locale}. */
@Replaces("java.util.Locale")
public final class LocaleMethods {

    private LocaleMethods() {
    }

    public static Locale of(String language) {
        return new Locale(language);
    }

    public static Locale of(String language, String country) {
        return new Locale(language, country);
    }

    public static Locale of(String language, String country, String variant) {
        return new Locale(language, country, variant);
    }

    public static Stream<Locale> availableLocales() {
        return Arrays.stream(Locale.getAvailableLocales());
    }
}
