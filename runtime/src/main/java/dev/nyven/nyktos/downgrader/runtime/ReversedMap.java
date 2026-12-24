package dev.nyven.nyktos.downgrader.runtime;

import java.util.AbstractMap;
import java.util.Collection;
import java.util.Map;
import java.util.Set;

/** A view of a {@code LinkedHashMap} in reverse order. Changes go to the original. */
final class ReversedMap<K, V> extends AbstractMap<K, V> {

    private final Map<K, V> original;

    ReversedMap(Map<K, V> original) {
        this.original = original;
    }

    Map<K, V> original() {
        return original;
    }

    @Override
    public Set<Entry<K, V>> entrySet() {
        return new ReversedSet<>(original.entrySet());
    }

    @Override
    public Set<K> keySet() {
        return new ReversedSet<>(original.keySet());
    }

    @Override
    public Collection<V> values() {
        return new ReversedValues<>(original.values());
    }

    @Override
    public V get(Object key) {
        return original.get(key);
    }

    @Override
    public boolean containsKey(Object key) {
        return original.containsKey(key);
    }

    @Override
    public V put(K key, V value) {
        return original.put(key, value); // as in the JDK, a new entry is the last one of the original map
    }

    @Override
    public V remove(Object key) {
        return original.remove(key);
    }

    @Override
    public void clear() {
        original.clear();
    }
}
