package dev.nyven.nyktos.downgrader.runtime;

import java.util.AbstractList;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;

/** A view of a list in reverse order. Changes go to the original. */
final class ReversedList<E> extends AbstractList<E> implements ReversedCollection {

    private final List<E> original;

    ReversedList(List<E> original) {
        this.original = original;
    }

    List<E> original() {
        return original;
    }

    @Override
    public E get(int index) {
        return original.get(mirror(index, size()));
    }

    @Override
    public E set(int index, E element) {
        return original.set(mirror(index, size()), element);
    }

    @Override
    public void add(int index, E element) {
        int size = size();
        if (index < 0 || index > size) {
            throw new IndexOutOfBoundsException("Index " + index + " out of bounds for length " + size);
        }
        original.add(size - index, element);
        modCount++;
    }

    @Override
    public E remove(int index) {
        E removed = original.remove(mirror(index, size()));
        modCount++;
        return removed;
    }

    @Override
    public int size() {
        return original.size();
    }

    @Override
    public Iterator<E> iterator() {
        return listIterator(0);
    }

    @Override
    public ListIterator<E> listIterator(int index) {
        return new ReversedListIterator<>(original, index);
    }

    private static int mirror(int index, int size) {
        return size - 1 - ObjectsMethods.checkIndex(index, size);
    }
}
