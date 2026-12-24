package dev.nyven.nyktos.downgrader.runtime;

import java.util.AbstractCollection;
import java.util.Collection;
import java.util.Iterator;

/** A view of the values of a map in reverse order. */
final class ReversedValues<E> extends AbstractCollection<E> implements ReversedCollection {

    private final Collection<E> original;

    ReversedValues(Collection<E> original) {
        this.original = original;
    }

    Collection<E> original() {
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
}
