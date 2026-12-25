package dev.nyven.nyktos.downgrader.runtime;

import java.util.List;
import java.util.ListIterator;

/** Iterates backwards over a list. */
final class ReversedListIterator<E> implements ListIterator<E> {

    private final List<E> original;
    private final ListIterator<E> iterator;

    ReversedListIterator(List<E> original, int index) {
        this.original = original;
        iterator = original.listIterator(original.size() - index);
    }

    @Override
    public boolean hasNext() {
        return iterator.hasPrevious();
    }

    @Override
    public E next() {
        return iterator.previous();
    }

    @Override
    public boolean hasPrevious() {
        return iterator.hasNext();
    }

    @Override
    public E previous() {
        return iterator.next();
    }

    @Override
    public int nextIndex() {
        return original.size() - iterator.nextIndex();
    }

    @Override
    public int previousIndex() {
        return nextIndex() - 1;
    }

    @Override
    public void remove() {
        iterator.remove();
    }

    @Override
    public void set(E element) {
        iterator.set(element);
    }

    @Override
    public void add(E element) {
        iterator.add(element);
        iterator.previous();
    }
}
