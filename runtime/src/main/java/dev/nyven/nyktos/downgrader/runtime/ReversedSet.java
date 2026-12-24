package dev.nyven.nyktos.downgrader.runtime;

import java.util.AbstractSet;
import java.util.Iterator;
import java.util.Set;

/** A view of a {@code LinkedHashSet}, or of the keys or entries of a map, in reverse order. */
final class ReversedSet<E> extends AbstractSet<E> implements ReversedCollection {

    private final Set<E> original;

    ReversedSet(Set<E> original) {
        this.original = original;
    }

    Set<E> original() {
        return original;
    }

    @Override
    public Iterator<E> iterator() {
        return new ReversedIterator<>(original);
    }

    @Override
    public int size() {
        return original.size();
    }

    @Override
    public boolean contains(Object o) {
        return original.contains(o);
    }

    @Override
    public boolean add(E e) {
        return original.add(e); // as in the JDK, the new element is the last one of the original set
    }

    @Override
    public boolean remove(Object o) {
        return original.remove(o);
    }

    @Override
    public void clear() {
        original.clear();
    }
}
