package dev.nyven.nyktos.downgrader.runtime;

import java.util.concurrent.atomic.AtomicLong;

/** Replacements for {@link AtomicLong}. They use the strongest memory order, which is always allowed. */
@Replaces("java.util.concurrent.atomic.AtomicLong")
public final class AtomicLongMethods {

    private AtomicLongMethods() {
    }

    public static long getPlain(AtomicLong self) {
        return self.get();
    }

    public static long getOpaque(AtomicLong self) {
        return self.get();
    }

    public static long getAcquire(AtomicLong self) {
        return self.get();
    }

    public static void setPlain(AtomicLong self, long value) {
        self.set(value);
    }

    public static void setOpaque(AtomicLong self, long value) {
        self.set(value);
    }

    public static void setRelease(AtomicLong self, long value) {
        self.lazySet(value);
    }

    public static long compareAndExchange(AtomicLong self, long expected, long value) {
        while (true) {
            long current = self.get();
            if (current != expected || self.compareAndSet(expected, value)) {
                return current;
            }
        }
    }

    public static long compareAndExchangeAcquire(AtomicLong self, long expected, long value) {
        return compareAndExchange(self, expected, value);
    }

    public static long compareAndExchangeRelease(AtomicLong self, long expected, long value) {
        return compareAndExchange(self, expected, value);
    }

    public static boolean weakCompareAndSetPlain(AtomicLong self, long expected, long value) {
        return self.compareAndSet(expected, value);
    }

    public static boolean weakCompareAndSetVolatile(AtomicLong self, long expected, long value) {
        return self.compareAndSet(expected, value);
    }

    public static boolean weakCompareAndSetAcquire(AtomicLong self, long expected, long value) {
        return self.compareAndSet(expected, value);
    }

    public static boolean weakCompareAndSetRelease(AtomicLong self, long expected, long value) {
        return self.compareAndSet(expected, value);
    }
}
