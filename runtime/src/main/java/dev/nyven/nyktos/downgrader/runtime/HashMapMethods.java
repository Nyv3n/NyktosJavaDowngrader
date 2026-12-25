package dev.nyven.nyktos.downgrader.runtime;

import java.util.HashMap;

/** Replacements for {@link HashMap}. */
@Replaces("java.util.HashMap")
public final class HashMapMethods {

    private HashMapMethods() {
    }

    public static <K, V> HashMap<K, V> newHashMap(int entries) {
        return new HashMap<>(capacity(entries));
    }

    /** Returns the capacity needed to hold the entries without resizing. */
    static int capacity(int entries) {
        if (entries < 0) {
            throw new IllegalArgumentException("Negative number of mappings: " + entries);
        }
        return (int) Math.min(Integer.MAX_VALUE, (long) Math.ceil(entries / 0.75));
    }
}
