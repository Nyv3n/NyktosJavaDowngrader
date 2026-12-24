package dev.nyven.nyktos.downgrader.runtime;

import java.util.HashSet;

/** Replacements for {@link HashSet}. */
@Replaces("java.util.HashSet")
public final class HashSetMethods {

    private HashSetMethods() {
    }

    public static <E> HashSet<E> newHashSet(int elements) {
        return new HashSet<>(HashMapMethods.capacity(elements));
    }
}
