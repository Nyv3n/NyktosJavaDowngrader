package dev.nyven.nyktos.downgrader.runtime;

import java.util.Currency;

/** Replacements for {@link Currency}. */
@Replaces("java.util.Currency")
public final class CurrencyMethods {

    private CurrencyMethods() {
    }

    public static String getNumericCodeAsString(Currency self) {
        return String.format("%03d", self.getNumericCode());
    }
}
