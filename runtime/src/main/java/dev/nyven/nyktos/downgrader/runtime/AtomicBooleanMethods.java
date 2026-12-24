package dev.nyven.nyktos.downgrader.runtime;

import java.util.concurrent.atomic.AtomicBoolean;

/** Replacements for {@link AtomicBoolean}. They use the strongest memory order, which is always allowed. */
@Replaces("java.util.concurrent.atomic.AtomicBoolean")
public final class AtomicBooleanMethods {

    private AtomicBooleanMethods() {
    }

    public static boolean getPlain(AtomicBoolean self) {
        return self.get();
    }

    public static boolean getOpaque(AtomicBoolean self) {
        return self.get();
    }

    public static boolean getAcquire(AtomicBoolean self) {
        return self.get();
    }

    public static void setPlain(AtomicBoolean self, boolean value) {
        self.set(value);
    }

    public static void setOpaque(AtomicBoolean self, boolean value) {
        self.set(value);
    }

    public static void setRelease(AtomicBoolean self, boolean value) {
        self.lazySet(value);
    }

    public static boolean compareAndExchange(AtomicBoolean self, boolean expected, boolean value) {
        while (true) {
            boolean current = self.get();
            if (current != expected || self.compareAndSet(expected, value)) {
                return current;
            }
        }
    }

    public static boolean compareAndExchangeAcquire(AtomicBoolean self, boolean expected, boolean value) {
        return compareAndExchange(self, expected, value);
    }

    public static boolean compareAndExchangeRelease(AtomicBoolean self, boolean expected, boolean value) {
        return compareAndExchange(self, expected, value);
    }

    public static boolean weakCompareAndSetPlain(AtomicBoolean self, boolean expected, boolean value) {
        return self.compareAndSet(expected, value);
    }

    public static boolean weakCompareAndSetVolatile(AtomicBoolean self, boolean expected, boolean value) {
        return self.compareAndSet(expected, value);
    }

    public static boolean weakCompareAndSetAcquire(AtomicBoolean self, boolean expected, boolean value) {
        return self.compareAndSet(expected, value);
    }

    public static boolean weakCompareAndSetRelease(AtomicBoolean self, boolean expected, boolean value) {
        return self.compareAndSet(expected, value);
    }
}
