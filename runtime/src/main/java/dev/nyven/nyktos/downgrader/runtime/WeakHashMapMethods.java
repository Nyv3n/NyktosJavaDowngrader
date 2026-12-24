package dev.nyven.nyktos.downgrader.runtime;

import java.util.WeakHashMap;

/** Replacements for {@link WeakHashMap}. */
@Replaces("java.util.WeakHashMap")
public final class WeakHashMapMethods {

    private WeakHashMapMethods() {
    }

    public static <K, V> WeakHashMap<K, V> newWeakHashMap(int entries) {
        return new WeakHashMap<>(HashMapMethods.capacity(entries));
    }
}
