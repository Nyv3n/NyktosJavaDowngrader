package dev.nyven.nyktos.downgrader.runtime;

import java.util.Deque;

/** Replacements for {@link Deque}. */
@Replaces("java.util.Deque")
public final class DequeMethods {

    private DequeMethods() {
    }

    @Difference("The result for a LinkedList is no List.")
    public static <E> Deque<E> reversed(Deque<E> self) {
        return self instanceof ReversedDeque ? ((ReversedDeque<E>) self).original() : new ReversedDeque<>(self);
    }
}
