package dev.nyven.nyktos.downgrader.runtime;

import java.util.concurrent.atomic.AtomicLongArray;

/** Replacements for {@link AtomicLongArray}. They use the strongest memory order, which is always allowed. */
@Replaces("java.util.concurrent.atomic.AtomicLongArray")
public final class AtomicLongArrayMethods {

    private AtomicLongArrayMethods() {
    }

    public static long getPlain(AtomicLongArray self, int index) {
        return self.get(index);
    }

    public static long getOpaque(AtomicLongArray self, int index) {
        return self.get(index);
    }

    public static long getAcquire(AtomicLongArray self, int index) {
        return self.get(index);
    }

    public static void setPlain(AtomicLongArray self, int index, long value) {
        self.set(index, value);
    }

    public static void setOpaque(AtomicLongArray self, int index, long value) {
        self.set(index, value);
    }

    public static void setRelease(AtomicLongArray self, int index, long value) {
        self.lazySet(index, value);
    }

    public static long compareAndExchange(AtomicLongArray self, int index, long expected, long value) {
        while (true) {
            long current = self.get(index);
            if (current != expected || self.compareAndSet(index, expected, value)) {
                return current;
            }
        }
    }

    public static long compareAndExchangeAcquire(AtomicLongArray self, int index, long expected, long value) {
        return compareAndExchange(self, index, expected, value);
    }

    public static long compareAndExchangeRelease(AtomicLongArray self, int index, long expected, long value) {
        return compareAndExchange(self, index, expected, value);
    }

    public static boolean weakCompareAndSetPlain(AtomicLongArray self, int index, long expected, long value) {
        return self.compareAndSet(index, expected, value);
    }

    public static boolean weakCompareAndSetVolatile(AtomicLongArray self, int index, long expected, long value) {
        return self.compareAndSet(index, expected, value);
    }

    public static boolean weakCompareAndSetAcquire(AtomicLongArray self, int index, long expected, long value) {
        return self.compareAndSet(index, expected, value);
    }

    public static boolean weakCompareAndSetRelease(AtomicLongArray self, int index, long expected, long value) {
        return self.compareAndSet(index, expected, value);
    }
}
