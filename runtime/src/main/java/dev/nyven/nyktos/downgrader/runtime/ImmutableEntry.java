package dev.nyven.nyktos.downgrader.runtime;

import java.util.AbstractMap;

/** The entry behind {@code Map.entry}. */
final class ImmutableEntry<K, V> extends AbstractMap.SimpleImmutableEntry<K, V> {

    private static final long serialVersionUID = 1L;

    ImmutableEntry(K key, V value) {
        super(key, value);
    }
}
