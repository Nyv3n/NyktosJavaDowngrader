package dev.nyven.nyktos.downgrader.runtime;

import java.util.concurrent.atomic.AtomicReferenceArray;

/** Replacements for {@link AtomicReferenceArray}. They use the strongest memory order, which is always allowed. */
@Replaces("java.util.concurrent.atomic.AtomicReferenceArray")
public final class AtomicReferenceArrayMethods {

    private AtomicReferenceArrayMethods() {
    }

    public static <E> E getPlain(AtomicReferenceArray<E> self, int index) {
        return self.get(index);
    }

    public static <E> E getOpaque(AtomicReferenceArray<E> self, int index) {
        return self.get(index);
    }

    public static <E> E getAcquire(AtomicReferenceArray<E> self, int index) {
        return self.get(index);
    }

    public static <E> void setPlain(AtomicReferenceArray<E> self, int index, E value) {
        self.set(index, value);
    }

    public static <E> void setOpaque(AtomicReferenceArray<E> self, int index, E value) {
        self.set(index, value);
    }

    public static <E> void setRelease(AtomicReferenceArray<E> self, int index, E value) {
        self.lazySet(index, value);
    }

    public static <E> E compareAndExchange(AtomicReferenceArray<E> self, int index, E expected, E value) {
        while (true) {
            E current = self.get(index);
            if (current != expected || self.compareAndSet(index, expected, value)) {
                return current;
            }
        }
    }

    public static <E> E compareAndExchangeAcquire(AtomicReferenceArray<E> self, int index, E expected, E value) {
        return compareAndExchange(self, index, expected, value);
    }

    public static <E> E compareAndExchangeRelease(AtomicReferenceArray<E> self, int index, E expected, E value) {
        return compareAndExchange(self, index, expected, value);
    }

    public static <E> boolean weakCompareAndSetPlain(AtomicReferenceArray<E> self, int index, E expected, E value) {
        return self.compareAndSet(index, expected, value);
    }

    public static <E> boolean weakCompareAndSetVolatile(AtomicReferenceArray<E> self, int index, E expected, E value) {
        return self.compareAndSet(index, expected, value);
    }

    public static <E> boolean weakCompareAndSetAcquire(AtomicReferenceArray<E> self, int index, E expected, E value) {
        return self.compareAndSet(index, expected, value);
    }

    public static <E> boolean weakCompareAndSetRelease(AtomicReferenceArray<E> self, int index, E expected, E value) {
        return self.compareAndSet(index, expected, value);
    }
}
