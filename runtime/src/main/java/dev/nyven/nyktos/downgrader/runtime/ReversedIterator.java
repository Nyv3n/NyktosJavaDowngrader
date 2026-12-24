package dev.nyven.nyktos.downgrader.runtime;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

/** Iterates backwards over a collection that can only be read forwards. Works on a copy. */
final class ReversedIterator<E> implements Iterator<E> {

    private final Collection<E> original;
    private final List<E> elements;
    private int next;
    private boolean canRemove;

    ReversedIterator(Collection<E> original) {
        this.original = original;
        elements = new ArrayList<>(original);
        next = elements.size();
    }

    @Override
    public boolean hasNext() {
        return next > 0;
    }

    @Override
    public E next() {
        if (next == 0) {
            throw new NoSuchElementException();
        }
        canRemove = true;
        return elements.get(--next);
    }

    @Override
    public void remove() {
        if (!canRemove) {
            throw new IllegalStateException();
        }
        canRemove = false;
        // By position, because values of a map can occur several times. All elements before are still there.
        Iterator<E> iterator = original.iterator();
        for (int i = 0; i <= next; i++) {
            iterator.next();
        }
        iterator.remove();
    }
}
