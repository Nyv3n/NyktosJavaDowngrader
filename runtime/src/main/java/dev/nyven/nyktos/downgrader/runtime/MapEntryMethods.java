package dev.nyven.nyktos.downgrader.runtime;

import java.util.Map;

/** Replacements for {@link java.util.Map.Entry}. */
@Replaces("java.util.Map$Entry")
public final class MapEntryMethods {

    private MapEntryMethods() {
    }

    @SuppressWarnings("unchecked")
    public static <K, V> Map.Entry<K, V> copyOf(Map.Entry<? extends K, ? extends V> entry) {
        return entry instanceof ImmutableEntry ? (Map.Entry<K, V>) entry
                : MapMethods.entry(entry.getKey(), entry.getValue());
    }
}
