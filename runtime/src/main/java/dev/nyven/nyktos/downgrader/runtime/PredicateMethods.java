package dev.nyven.nyktos.downgrader.runtime;

import java.util.function.Predicate;

/** Replacements for {@link Predicate}. */
@Replaces("java.util.function.Predicate")
public final class PredicateMethods {

    private PredicateMethods() {
    }

    @SuppressWarnings("unchecked")
    public static <T> Predicate<T> not(Predicate<? super T> target) {
        return (Predicate<T>) target.negate();
    }
}
