package dev.nyven.nyktos.downgrader.runtime;

import java.util.NavigableSet;
import java.util.SortedSet;

/** Replacements for {@link SortedSet} and {@link NavigableSet}. */
@Replaces("java.util.SortedSet")
public final class SortedSetMethods {

    private SortedSetMethods() {
    }

    public static <E> E getFirst(SortedSet<E> self) {
        return self.first();
    }

    public static <E> E getLast(SortedSet<E> self) {
        return self.last();
    }

    public static <E> E removeFirst(SortedSet<E> self) {
        E element = self.first();
        self.remove(element);
        return element;
    }

    public static <E> E removeLast(SortedSet<E> self) {
        E element = self.last();
        self.remove(element);
        return element;
    }

    public static <E> void addFirst(SortedSet<E> self, E element) {
        throw new UnsupportedOperationException();
    }

    public static <E> void addLast(SortedSet<E> self, E element) {
        throw new UnsupportedOperationException();
    }

    @Difference("Works for sets that are a NavigableSet, as all sets of the JDK are.")
    public static <E> SortedSet<E> reversed(SortedSet<E> self) {
        if (self instanceof NavigableSet) {
            return ((NavigableSet<E>) self).descendingSet();
        }
        throw new UnsupportedOperationException(self.getClass() + " is not a NavigableSet");
    }
}
