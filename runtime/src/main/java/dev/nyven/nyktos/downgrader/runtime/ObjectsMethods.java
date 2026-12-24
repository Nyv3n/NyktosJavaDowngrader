package dev.nyven.nyktos.downgrader.runtime;

import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

/** Replacements for {@link Objects}. */
@Replaces("java.util.Objects")
public final class ObjectsMethods {

    private ObjectsMethods() {
    }

    public static <T> T requireNonNullElse(T object, T other) {
        return object != null ? object : Objects.requireNonNull(other, "defaultObj");
    }

    public static <T> T requireNonNullElseGet(T object, Supplier<? extends T> supplier) {
        return object != null ? object
                : Objects.requireNonNull(Objects.requireNonNull(supplier, "supplier").get(), "supplier.get()");
    }

    public static String toIdentityString(Object object) {
        Objects.requireNonNull(object);
        return object.getClass().getName() + "@" + Integer.toHexString(System.identityHashCode(object));
    }

    public static int checkIndex(int index, int length) {
        return (int) checkIndex((long) index, (long) length);
    }

    public static int checkFromToIndex(int from, int to, int length) {
        return (int) checkFromToIndex(from, to, length, IndexOutOfBoundsException::new);
    }

    public static int checkFromIndexSize(int from, int size, int length) {
        return (int) checkFromIndexSize((long) from, (long) size, (long) length);
    }

    public static long checkIndex(long index, long length) {
        if (index < 0 || index >= length) {
            throw new IndexOutOfBoundsException("Index " + index + " out of bounds for length " + length);
        }
        return index;
    }

    public static long checkFromToIndex(long from, long to, long length) {
        return checkFromToIndex(from, to, length, IndexOutOfBoundsException::new);
    }

    public static long checkFromIndexSize(long from, long size, long length) {
        if (from < 0 || size < 0 || length < 0 || size > length - from) {
            throw new IndexOutOfBoundsException("Range [" + from + ", " + from + " + " + size
                    + ") out of bounds for length " + length);
        }
        return from;
    }

    static long checkFromToIndex(long from, long to, long length, Function<String, RuntimeException> exception) {
        if (from < 0 || from > to || to > length) {
            throw exception.apply("Range [" + from + ", " + to + ") out of bounds for length " + length);
        }
        return from;
    }
}
