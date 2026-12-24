package dev.nyven.nyktos.downgrader.runtime;

import java.util.AbstractMap;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Set;
import java.util.SortedMap;

/**
 * Replacements for {@code SequencedMap}, {@link LinkedHashMap} and {@link SortedMap}.
 *
 * <p>On the target only {@link LinkedHashMap} and {@link SortedMap} have a first and a last entry.
 */
@Replaces({"java.util.SequencedMap", "java.util.LinkedHashMap", "java.util.SortedMap", "java.util.NavigableMap",
        "java.util.TreeMap", "java.util.concurrent.ConcurrentSkipListMap"})
@Difference("The last entry of a LinkedHashMap is found by going through the whole map.")
public final class SequencedMapMethods {

    private SequencedMapMethods() {
    }

    public static <K, V> LinkedHashMap<K, V> newLinkedHashMap(int entries) {
        return new LinkedHashMap<>(HashMapMethods.capacity(entries));
    }

    public static <K, V> Map.Entry<K, V> firstEntry(Map<K, V> self) {
        if (self instanceof NavigableMap) {
            return ((NavigableMap<K, V>) self).firstEntry();
        }
        Iterator<Map.Entry<K, V>> entries = self.entrySet().iterator();
        return entries.hasNext() ? new AbstractMap.SimpleImmutableEntry<>(entries.next()) : null;
    }

    public static <K, V> Map.Entry<K, V> lastEntry(Map<K, V> self) {
        if (self instanceof NavigableMap) {
            return ((NavigableMap<K, V>) self).lastEntry();
        }
        Map.Entry<K, V> last = null;
        for (Map.Entry<K, V> entry : self.entrySet()) {
            last = entry;
        }
        return last == null ? null : new AbstractMap.SimpleImmutableEntry<>(last);
    }

    public static <K, V> Map.Entry<K, V> pollFirstEntry(Map<K, V> self) {
        return remove(self, firstEntry(self));
    }

    public static <K, V> Map.Entry<K, V> pollLastEntry(Map<K, V> self) {
        return remove(self, lastEntry(self));
    }

    public static <K, V> V putFirst(Map<K, V> self, K key, V value) {
        if (self instanceof ReversedMap) {
            return putLast(((ReversedMap<K, V>) self).original(), key, value);
        }
        checkLinked(self);
        V previous = self.remove(key);
        Map<K, V> others = new LinkedHashMap<>(self);
        self.clear();
        self.put(key, value);
        self.putAll(others);
        return previous;
    }

    public static <K, V> V putLast(Map<K, V> self, K key, V value) {
        if (self instanceof ReversedMap) {
            return putFirst(((ReversedMap<K, V>) self).original(), key, value);
        }
        checkLinked(self);
        V previous = self.remove(key);
        self.put(key, value);
        return previous;
    }

    public static <K, V> Map<K, V> reversed(Map<K, V> self) {
        if (self instanceof NavigableMap) {
            return ((NavigableMap<K, V>) self).descendingMap();
        }
        return self instanceof ReversedMap ? ((ReversedMap<K, V>) self).original() : new ReversedMap<>(self);
    }

    public static <K, V> Set<K> sequencedKeySet(Map<K, V> self) {
        return self.keySet();
    }

    public static <K, V> Collection<V> sequencedValues(Map<K, V> self) {
        return self.values();
    }

    public static <K, V> Set<Map.Entry<K, V>> sequencedEntrySet(Map<K, V> self) {
        return self.entrySet();
    }

    private static <K, V> Map.Entry<K, V> remove(Map<K, V> map, Map.Entry<K, V> entry) {
        if (entry != null) {
            map.remove(entry.getKey());
        }
        return entry;
    }

    private static void checkLinked(Map<?, ?> self) {
        if (!(self instanceof LinkedHashMap)) {
            throw new UnsupportedOperationException();
        }
    }
}
