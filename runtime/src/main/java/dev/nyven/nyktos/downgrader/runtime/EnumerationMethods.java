package dev.nyven.nyktos.downgrader.runtime;

import java.util.Enumeration;
import java.util.Iterator;

/** Replacements for {@link Enumeration}. */
@Replaces("java.util.Enumeration")
public final class EnumerationMethods {

    private EnumerationMethods() {
    }

    public static <E> Iterator<E> asIterator(Enumeration<E> self) {
        return new Iterator<E>() {
            @Override
            public boolean hasNext() {
                return self.hasMoreElements();
            }

            @Override
            public E next() {
                return self.nextElement();
            }
        };
    }
}
