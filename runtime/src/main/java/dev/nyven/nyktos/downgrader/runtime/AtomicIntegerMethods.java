package dev.nyven.nyktos.downgrader.runtime;

import java.util.concurrent.atomic.AtomicInteger;

/** Replacements for {@link AtomicInteger}. They use the strongest memory order, which is always allowed. */
@Replaces("java.util.concurrent.atomic.AtomicInteger")
public final class AtomicIntegerMethods {

    private AtomicIntegerMethods() {
    }

    public static int getPlain(AtomicInteger self) {
        return self.get();
    }

    public static int getOpaque(AtomicInteger self) {
        return self.get();
    }

    public static int getAcquire(AtomicInteger self) {
        return self.get();
    }

    public static void setPlain(AtomicInteger self, int value) {
        self.set(value);
    }

    public static void setOpaque(AtomicInteger self, int value) {
        self.set(value);
    }

    public static void setRelease(AtomicInteger self, int value) {
        self.lazySet(value);
    }

    public static int compareAndExchange(AtomicInteger self, int expected, int value) {
        while (true) {
            int current = self.get();
            if (current != expected || self.compareAndSet(expected, value)) {
                return current;
            }
        }
    }

    public static int compareAndExchangeAcquire(AtomicInteger self, int expected, int value) {
        return compareAndExchange(self, expected, value);
    }

    public static int compareAndExchangeRelease(AtomicInteger self, int expected, int value) {
        return compareAndExchange(self, expected, value);
    }

    public static boolean weakCompareAndSetPlain(AtomicInteger self, int expected, int value) {
        return self.compareAndSet(expected, value);
    }

    public static boolean weakCompareAndSetVolatile(AtomicInteger self, int expected, int value) {
        return self.compareAndSet(expected, value);
    }

    public static boolean weakCompareAndSetAcquire(AtomicInteger self, int expected, int value) {
        return self.compareAndSet(expected, value);
    }

    public static boolean weakCompareAndSetRelease(AtomicInteger self, int expected, int value) {
        return self.compareAndSet(expected, value);
    }
}
