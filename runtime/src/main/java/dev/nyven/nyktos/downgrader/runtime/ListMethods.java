package dev.nyven.nyktos.downgrader.runtime;

import java.util.Collection;
import java.util.LinkedList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.CopyOnWriteArrayList;

/** Replacements for {@link List}. */
@Replaces("java.util.List")
public final class ListMethods {

    private ListMethods() {
    }

    public static <E> E getFirst(List<E> self) {
        return elementAt(self, false);
    }

    public static <E> E getLast(List<E> self) {
        return elementAt(self, true);
    }

    public static <E> E removeFirst(List<E> self) {
        checkNotEmpty(self);
        return self.remove(0);
    }

    public static <E> E removeLast(List<E> self) {
        checkNotEmpty(self);
        return self.remove(self.size() - 1);
    }

    public static <E> void addFirst(List<E> self, E element) {
        self.add(0, element);
    }

    public static <E> void addLast(List<E> self, E element) {
        self.add(element);
    }

    public static <E> List<E> reversed(List<E> self) {
        if (self instanceof LinkedList) {
            return LinkedListMethods.reversed((LinkedList<E>) self);
        }
        return self instanceof ReversedList ? ((ReversedList<E>) self).original() : new ReversedList<>(self);
    }

    @SuppressWarnings("unchecked")
    public static <E> List<E> copyOf(Collection<? extends E> elements) {
        return elements instanceof ImmutableList ? (List<E>) elements : new ImmutableList<>(elements.toArray());
    }

    @SafeVarargs
    public static <E> List<E> of(E... elements) {
        return new ImmutableList<>(java.util.Arrays.copyOf(elements, elements.length, Object[].class));
    }

    public static <E> List<E> of() {
        return new ImmutableList<>(new Object[] {});
    }

    public static <E> List<E> of(E e1) {
        return new ImmutableList<>(new Object[] {e1});
    }

    public static <E> List<E> of(E e1, E e2) {
        return new ImmutableList<>(new Object[] {e1, e2});
    }

    public static <E> List<E> of(E e1, E e2, E e3) {
        return new ImmutableList<>(new Object[] {e1, e2, e3});
    }

    public static <E> List<E> of(E e1, E e2, E e3, E e4) {
        return new ImmutableList<>(new Object[] {e1, e2, e3, e4});
    }

    public static <E> List<E> of(E e1, E e2, E e3, E e4, E e5) {
        return new ImmutableList<>(new Object[] {e1, e2, e3, e4, e5});
    }

    public static <E> List<E> of(E e1, E e2, E e3, E e4, E e5, E e6) {
        return new ImmutableList<>(new Object[] {e1, e2, e3, e4, e5, e6});
    }

    public static <E> List<E> of(E e1, E e2, E e3, E e4, E e5, E e6, E e7) {
        return new ImmutableList<>(new Object[] {e1, e2, e3, e4, e5, e6, e7});
    }

    public static <E> List<E> of(E e1, E e2, E e3, E e4, E e5, E e6, E e7, E e8) {
        return new ImmutableList<>(new Object[] {e1, e2, e3, e4, e5, e6, e7, e8});
    }

    public static <E> List<E> of(E e1, E e2, E e3, E e4, E e5, E e6, E e7, E e8, E e9) {
        return new ImmutableList<>(new Object[] {e1, e2, e3, e4, e5, e6, e7, e8, e9});
    }

    public static <E> List<E> of(E e1, E e2, E e3, E e4, E e5, E e6, E e7, E e8, E e9, E e10) {
        return new ImmutableList<>(new Object[] {e1, e2, e3, e4, e5, e6, e7, e8, e9, e10});
    }

    @SuppressWarnings("unchecked")
    private static <E> E elementAt(List<E> list, boolean last) {
        if (list instanceof CopyOnWriteArrayList) { // another thread may change it between two calls
            Object[] elements = list.toArray();
            if (elements.length == 0) {
                throw new NoSuchElementException();
            }
            return (E) elements[last ? elements.length - 1 : 0];
        }
        checkNotEmpty(list);
        return list.get(last ? list.size() - 1 : 0);
    }

    private static void checkNotEmpty(List<?> list) {
        if (list.isEmpty()) {
            throw new NoSuchElementException();
        }
    }
}
