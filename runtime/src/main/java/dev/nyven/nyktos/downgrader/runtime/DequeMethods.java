package dev.nyven.nyktos.downgrader.runtime;

import java.util.Deque;
import java.util.LinkedList;

/** Replacements for {@link Deque}. */
@Replaces("java.util.Deque")
public final class DequeMethods {

    private DequeMethods() {
    }

    public static <E> Deque<E> reversed(Deque<E> self) {
        if (self instanceof LinkedList) {
            return LinkedListMethods.reversed((LinkedList<E>) self);
        }
        return self instanceof ReversedDeque ? ((ReversedDeque<E>) self).original() : new ReversedDeque<>(self);
    }
}
