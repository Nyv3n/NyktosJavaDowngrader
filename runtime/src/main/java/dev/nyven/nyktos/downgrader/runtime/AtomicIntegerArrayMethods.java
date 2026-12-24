package dev.nyven.nyktos.downgrader.runtime;

import java.util.concurrent.atomic.AtomicIntegerArray;

/** Replacements for {@link AtomicIntegerArray}. They use the strongest memory order, which is always allowed. */
@Replaces("java.util.concurrent.atomic.AtomicIntegerArray")
public final class AtomicIntegerArrayMethods {

    private AtomicIntegerArrayMethods() {
    }

    public static int getPlain(AtomicIntegerArray self, int index) {
        return self.get(index);
    }

    public static int getOpaque(AtomicIntegerArray self, int index) {
        return self.get(index);
    }

    public static int getAcquire(AtomicIntegerArray self, int index) {
        return self.get(index);
    }

    public static void setPlain(AtomicIntegerArray self, int index, int value) {
        self.set(index, value);
    }

    public static void setOpaque(AtomicIntegerArray self, int index, int value) {
        self.set(index, value);
    }

    public static void setRelease(AtomicIntegerArray self, int index, int value) {
        self.lazySet(index, value);
    }

    public static int compareAndExchange(AtomicIntegerArray self, int index, int expected, int value) {
        while (true) {
            int current = self.get(index);
            if (current != expected || self.compareAndSet(index, expected, value)) {
                return current;
            }
        }
    }

    public static int compareAndExchangeAcquire(AtomicIntegerArray self, int index, int expected, int value) {
        return compareAndExchange(self, index, expected, value);
    }

    public static int compareAndExchangeRelease(AtomicIntegerArray self, int index, int expected, int value) {
        return compareAndExchange(self, index, expected, value);
    }

    public static boolean weakCompareAndSetPlain(AtomicIntegerArray self, int index, int expected, int value) {
        return self.compareAndSet(index, expected, value);
    }

    public static boolean weakCompareAndSetVolatile(AtomicIntegerArray self, int index, int expected, int value) {
        return self.compareAndSet(index, expected, value);
    }

    public static boolean weakCompareAndSetAcquire(AtomicIntegerArray self, int index, int expected, int value) {
        return self.compareAndSet(index, expected, value);
    }

    public static boolean weakCompareAndSetRelease(AtomicIntegerArray self, int index, int expected, int value) {
        return self.compareAndSet(index, expected, value);
    }
}
