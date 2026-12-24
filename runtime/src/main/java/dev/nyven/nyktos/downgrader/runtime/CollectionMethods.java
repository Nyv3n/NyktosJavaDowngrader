package dev.nyven.nyktos.downgrader.runtime;

import java.util.Collection;
import java.util.function.IntFunction;

/** Replacements for {@link Collection}. */
@Replaces("java.util.Collection")
public final class CollectionMethods {

    private CollectionMethods() {
    }

    public static <T> T[] toArray(Collection<?> self, IntFunction<T[]> generator) {
        return self.toArray(generator.apply(0));
    }
}
