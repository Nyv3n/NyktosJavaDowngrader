package dev.nyven.nyktos.downgrader.runtime;

import java.math.BigDecimal;

/** Replacements for {@link BigDecimal}. */
@Replaces("java.math.BigDecimal")
public final class BigDecimalMethods {

    private BigDecimalMethods() {
    }

    public static BigDecimal TWO() {
        return BigDecimal.valueOf(2);
    }
}
