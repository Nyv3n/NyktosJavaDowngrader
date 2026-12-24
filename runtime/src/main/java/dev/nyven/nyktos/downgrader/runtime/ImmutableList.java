package dev.nyven.nyktos.downgrader.runtime;

import java.io.Serializable;
import java.util.AbstractList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.RandomAccess;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/** The list behind {@code List.of}: cannot be changed and has no {@code null}. */
final class ImmutableList<E> extends AbstractList<E> implements RandomAccess, Serializable {

    private static final long serialVersionUID = 1L;

    @SuppressWarnings("serial") // as serializable as its elements
    private final Object[] elements;

    /** Takes over the array without a copy. */
    ImmutableList(Object[] elements) {
        for (Object element : elements) {
            Objects.requireNonNull(element);
        }
        this.elements = elements;
    }

    @Override
    @SuppressWarnings("unchecked")
    public E get(int index) {
        return (E) elements[index];
    }

    @Override
    public int size() {
        return elements.length;
    }

    @Override
    public boolean contains(Object o) {
        return indexOf(o) >= 0;
    }

    @Override
    public int indexOf(Object o) {
        return super.indexOf(Objects.requireNonNull(o));
    }

    @Override
    public int lastIndexOf(Object o) {
        return super.lastIndexOf(Objects.requireNonNull(o));
    }

    @Override
    public List<E> subList(int from, int to) {
        ObjectsMethods.checkFromToIndex(from, to, size());
        return new ImmutableList<>(java.util.Arrays.copyOfRange(elements, from, to));
    }

    @Override
    public Object[] toArray() {
        return java.util.Arrays.copyOf(elements, elements.length, Object[].class);
    }

    // AbstractList accepts some of these calls if they would change nothing. The original never does.

    @Override
    public boolean add(E e) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean addAll(Collection<? extends E> c) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean addAll(int index, Collection<? extends E> c) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void clear() {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean remove(Object o) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean removeAll(Collection<?> c) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean removeIf(Predicate<? super E> filter) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean retainAll(Collection<?> c) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void replaceAll(UnaryOperator<E> operator) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void sort(Comparator<? super E> c) {
        throw new UnsupportedOperationException();
    }
}
