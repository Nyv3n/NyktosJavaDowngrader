package dev.nyven.nyktos.downgrader.runtime;

import java.util.LinkedList;

/** Replacements for newer methods of {@link LinkedList}. */
@Replaces("java.util.LinkedList")
public final class LinkedListMethods {

    private LinkedListMethods() {
    }

    public static <E> LinkedList<E> reversed(LinkedList<E> self) {
        return self instanceof ReversedLinkedList ? ((ReversedLinkedList<E>) self).original()
                : new ReversedLinkedList<>(self);
    }
}
