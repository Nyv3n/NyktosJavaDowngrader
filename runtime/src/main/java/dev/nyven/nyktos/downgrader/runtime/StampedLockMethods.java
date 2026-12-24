package dev.nyven.nyktos.downgrader.runtime;

import java.util.concurrent.locks.StampedLock;

/** Replacements for {@link StampedLock}. */
@Replaces("java.util.concurrent.locks.StampedLock")
public final class StampedLockMethods {

    // The low bits of a stamp: 7 bits count the readers, the next one is the write lock.
    private static final long READERS = 0x7F;
    private static final long WRITE = 0x80;

    private StampedLockMethods() {
    }

    public static boolean isWriteLockStamp(long stamp) {
        return (stamp & (READERS | WRITE)) == WRITE;
    }

    public static boolean isReadLockStamp(long stamp) {
        return (stamp & READERS) != 0;
    }

    public static boolean isLockStamp(long stamp) {
        return (stamp & (READERS | WRITE)) != 0;
    }

    public static boolean isOptimisticReadStamp(long stamp) {
        return (stamp & (READERS | WRITE)) == 0 && stamp != 0;
    }
}
