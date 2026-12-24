package dev.nyven.nyktos.downgrader.runtime;

import java.util.Collection;
import java.util.Set;

/** Replacements for {@link Set}. */
@Replaces("java.util.Set")
public final class SetMethods {

    private SetMethods() {
    }

    @SuppressWarnings("unchecked")
    public static <E> Set<E> copyOf(Collection<? extends E> elements) {
        return elements instanceof ImmutableSet ? (Set<E>) elements : new ImmutableSet<>(elements);
    }

    @SafeVarargs
    public static <E> Set<E> of(E... elements) {
        return distinct(elements);
    }

    public static <E> Set<E> of() {
        return new ImmutableSet<>(java.util.Collections.<E>emptySet());
    }

    public static <E> Set<E> of(E e1) {
        return distinct(e1);
    }

    public static <E> Set<E> of(E e1, E e2) {
        return distinct(e1, e2);
    }

    public static <E> Set<E> of(E e1, E e2, E e3) {
        return distinct(e1, e2, e3);
    }

    public static <E> Set<E> of(E e1, E e2, E e3, E e4) {
        return distinct(e1, e2, e3, e4);
    }

    public static <E> Set<E> of(E e1, E e2, E e3, E e4, E e5) {
        return distinct(e1, e2, e3, e4, e5);
    }

    public static <E> Set<E> of(E e1, E e2, E e3, E e4, E e5, E e6) {
        return distinct(e1, e2, e3, e4, e5, e6);
    }

    public static <E> Set<E> of(E e1, E e2, E e3, E e4, E e5, E e6, E e7) {
        return distinct(e1, e2, e3, e4, e5, e6, e7);
    }

    public static <E> Set<E> of(E e1, E e2, E e3, E e4, E e5, E e6, E e7, E e8) {
        return distinct(e1, e2, e3, e4, e5, e6, e7, e8);
    }

    public static <E> Set<E> of(E e1, E e2, E e3, E e4, E e5, E e6, E e7, E e8, E e9) {
        return distinct(e1, e2, e3, e4, e5, e6, e7, e8, e9);
    }

    public static <E> Set<E> of(E e1, E e2, E e3, E e4, E e5, E e6, E e7, E e8, E e9, E e10) {
        return distinct(e1, e2, e3, e4, e5, e6, e7, e8, e9, e10);
    }

    @SafeVarargs
    private static <E> Set<E> distinct(E... elements) {
        Set<E> set = new ImmutableSet<>(java.util.Arrays.asList(elements));
        if (set.size() < elements.length) {
            throw new IllegalArgumentException("duplicate element in " + java.util.Arrays.toString(elements));
        }
        return set;
    }
}
