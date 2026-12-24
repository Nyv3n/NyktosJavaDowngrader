package dev.nyven.nyktos.downgrader.runtime;

import java.util.concurrent.atomic.AtomicReference;

/** Replacements for {@link AtomicReference}. They use the strongest memory order, which is always allowed. */
@Replaces("java.util.concurrent.atomic.AtomicReference")
public final class AtomicReferenceMethods {

    private AtomicReferenceMethods() {
    }

    public static <V> V getPlain(AtomicReference<V> self) {
        return self.get();
    }

    public static <V> V getOpaque(AtomicReference<V> self) {
        return self.get();
    }

    public static <V> V getAcquire(AtomicReference<V> self) {
        return self.get();
    }

    public static <V> void setPlain(AtomicReference<V> self, V value) {
        self.set(value);
    }

    public static <V> void setOpaque(AtomicReference<V> self, V value) {
        self.set(value);
    }

    public static <V> void setRelease(AtomicReference<V> self, V value) {
        self.lazySet(value);
    }

    public static <V> V compareAndExchange(AtomicReference<V> self, V expected, V value) {
        while (true) {
            V current = self.get();
            if (current != expected || self.compareAndSet(expected, value)) {
                return current;
            }
        }
    }

    public static <V> V compareAndExchangeAcquire(AtomicReference<V> self, V expected, V value) {
        return compareAndExchange(self, expected, value);
    }

    public static <V> V compareAndExchangeRelease(AtomicReference<V> self, V expected, V value) {
        return compareAndExchange(self, expected, value);
    }

    public static <V> boolean weakCompareAndSetPlain(AtomicReference<V> self, V expected, V value) {
        return self.compareAndSet(expected, value);
    }

    public static <V> boolean weakCompareAndSetVolatile(AtomicReference<V> self, V expected, V value) {
        return self.compareAndSet(expected, value);
    }

    public static <V> boolean weakCompareAndSetAcquire(AtomicReference<V> self, V expected, V value) {
        return self.compareAndSet(expected, value);
    }

    public static <V> boolean weakCompareAndSetRelease(AtomicReference<V> self, V expected, V value) {
        return self.compareAndSet(expected, value);
    }
}
