package dev.nyven.nyktos.downgrader.runtime;

import java.io.Serializable;
import java.util.AbstractSet;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

/** The set behind {@code Set.of}: cannot be changed and has no {@code null}. */
final class ImmutableSet<E> extends AbstractSet<E> implements Serializable {

    private static final long serialVersionUID = 1L;

    @SuppressWarnings("serial") // as serializable as its elements
    private final Set<E> elements;

    ImmutableSet(Collection<? extends E> elements) {
        elements.forEach(Objects::requireNonNull);
        this.elements = Collections.unmodifiableSet(new LinkedHashSet<>(elements));
    }

    @Override
    public Iterator<E> iterator() {
        return elements.iterator();
    }

    @Override
    public int size() {
        return elements.size();
    }

    @Override
    public boolean contains(Object o) {
        return elements.contains(Objects.requireNonNull(o));
    }

    @Override
    public boolean add(E e) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean addAll(Collection<? extends E> c) {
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
}
