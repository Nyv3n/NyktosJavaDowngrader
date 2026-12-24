package dev.nyven.nyktos.downgrader.runtime;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Objects;
import java.util.function.BiPredicate;

/** Replacements for {@link Arrays}. */
@Replaces("java.util.Arrays")
public final class ArraysMethods {

    private ArraysMethods() {
    }

    public static int mismatch(boolean[] a, boolean[] b) {
        return mismatch(a, 0, a.length, b, 0, b.length);
    }

    public static int mismatch(boolean[] a, int aFrom, int aTo, boolean[] b, int bFrom, int bTo) {
        checkRanges(a.length, aFrom, aTo, b.length, bFrom, bTo);
        int length = Math.min(aTo - aFrom, bTo - bFrom);
        for (int i = 0; i < length; i++) {
            if (a[aFrom + i] != b[bFrom + i]) {
                return i;
            }
        }
        return aTo - aFrom == bTo - bFrom ? -1 : length;
    }

    public static boolean equals(boolean[] a, int aFrom, int aTo, boolean[] b, int bFrom, int bTo) {
        return mismatch(a, aFrom, aTo, b, bFrom, bTo) < 0;
    }

    public static int compare(boolean[] a, boolean[] b) {
        return a == b ? 0 : a == null ? -1 : b == null ? 1 : compare(a, 0, a.length, b, 0, b.length);
    }

    public static int compare(boolean[] a, int aFrom, int aTo, boolean[] b, int bFrom, int bTo) {
        int i = mismatch(a, aFrom, aTo, b, bFrom, bTo);
        return i >= 0 && i < Math.min(aTo - aFrom, bTo - bFrom)
                ? Boolean.compare(a[aFrom + i], b[bFrom + i]) : (aTo - aFrom) - (bTo - bFrom);
    }

    public static int mismatch(byte[] a, byte[] b) {
        return mismatch(a, 0, a.length, b, 0, b.length);
    }

    public static int mismatch(byte[] a, int aFrom, int aTo, byte[] b, int bFrom, int bTo) {
        checkRanges(a.length, aFrom, aTo, b.length, bFrom, bTo);
        int length = Math.min(aTo - aFrom, bTo - bFrom);
        for (int i = 0; i < length; i++) {
            if (a[aFrom + i] != b[bFrom + i]) {
                return i;
            }
        }
        return aTo - aFrom == bTo - bFrom ? -1 : length;
    }

    public static boolean equals(byte[] a, int aFrom, int aTo, byte[] b, int bFrom, int bTo) {
        return mismatch(a, aFrom, aTo, b, bFrom, bTo) < 0;
    }

    public static int compare(byte[] a, byte[] b) {
        return a == b ? 0 : a == null ? -1 : b == null ? 1 : compare(a, 0, a.length, b, 0, b.length);
    }

    public static int compare(byte[] a, int aFrom, int aTo, byte[] b, int bFrom, int bTo) {
        int i = mismatch(a, aFrom, aTo, b, bFrom, bTo);
        return i >= 0 && i < Math.min(aTo - aFrom, bTo - bFrom)
                ? Byte.compare(a[aFrom + i], b[bFrom + i]) : (aTo - aFrom) - (bTo - bFrom);
    }

    public static int compareUnsigned(byte[] a, byte[] b) {
        return a == b ? 0 : a == null ? -1 : b == null ? 1 : compareUnsigned(a, 0, a.length, b, 0, b.length);
    }

    public static int compareUnsigned(byte[] a, int aFrom, int aTo, byte[] b, int bFrom, int bTo) {
        int i = mismatch(a, aFrom, aTo, b, bFrom, bTo);
        return i >= 0 && i < Math.min(aTo - aFrom, bTo - bFrom)
                ? ByteMethods.compareUnsigned(a[aFrom + i], b[bFrom + i]) : (aTo - aFrom) - (bTo - bFrom);
    }

    public static int mismatch(short[] a, short[] b) {
        return mismatch(a, 0, a.length, b, 0, b.length);
    }

    public static int mismatch(short[] a, int aFrom, int aTo, short[] b, int bFrom, int bTo) {
        checkRanges(a.length, aFrom, aTo, b.length, bFrom, bTo);
        int length = Math.min(aTo - aFrom, bTo - bFrom);
        for (int i = 0; i < length; i++) {
            if (a[aFrom + i] != b[bFrom + i]) {
                return i;
            }
        }
        return aTo - aFrom == bTo - bFrom ? -1 : length;
    }

    public static boolean equals(short[] a, int aFrom, int aTo, short[] b, int bFrom, int bTo) {
        return mismatch(a, aFrom, aTo, b, bFrom, bTo) < 0;
    }

    public static int compare(short[] a, short[] b) {
        return a == b ? 0 : a == null ? -1 : b == null ? 1 : compare(a, 0, a.length, b, 0, b.length);
    }

    public static int compare(short[] a, int aFrom, int aTo, short[] b, int bFrom, int bTo) {
        int i = mismatch(a, aFrom, aTo, b, bFrom, bTo);
        return i >= 0 && i < Math.min(aTo - aFrom, bTo - bFrom)
                ? Short.compare(a[aFrom + i], b[bFrom + i]) : (aTo - aFrom) - (bTo - bFrom);
    }

    public static int compareUnsigned(short[] a, short[] b) {
        return a == b ? 0 : a == null ? -1 : b == null ? 1 : compareUnsigned(a, 0, a.length, b, 0, b.length);
    }

    public static int compareUnsigned(short[] a, int aFrom, int aTo, short[] b, int bFrom, int bTo) {
        int i = mismatch(a, aFrom, aTo, b, bFrom, bTo);
        return i >= 0 && i < Math.min(aTo - aFrom, bTo - bFrom)
                ? ShortMethods.compareUnsigned(a[aFrom + i], b[bFrom + i]) : (aTo - aFrom) - (bTo - bFrom);
    }

    public static int mismatch(char[] a, char[] b) {
        return mismatch(a, 0, a.length, b, 0, b.length);
    }

    public static int mismatch(char[] a, int aFrom, int aTo, char[] b, int bFrom, int bTo) {
        checkRanges(a.length, aFrom, aTo, b.length, bFrom, bTo);
        int length = Math.min(aTo - aFrom, bTo - bFrom);
        for (int i = 0; i < length; i++) {
            if (a[aFrom + i] != b[bFrom + i]) {
                return i;
            }
        }
        return aTo - aFrom == bTo - bFrom ? -1 : length;
    }

    public static boolean equals(char[] a, int aFrom, int aTo, char[] b, int bFrom, int bTo) {
        return mismatch(a, aFrom, aTo, b, bFrom, bTo) < 0;
    }

    public static int compare(char[] a, char[] b) {
        return a == b ? 0 : a == null ? -1 : b == null ? 1 : compare(a, 0, a.length, b, 0, b.length);
    }

    public static int compare(char[] a, int aFrom, int aTo, char[] b, int bFrom, int bTo) {
        int i = mismatch(a, aFrom, aTo, b, bFrom, bTo);
        return i >= 0 && i < Math.min(aTo - aFrom, bTo - bFrom)
                ? Character.compare(a[aFrom + i], b[bFrom + i]) : (aTo - aFrom) - (bTo - bFrom);
    }

    public static int mismatch(int[] a, int[] b) {
        return mismatch(a, 0, a.length, b, 0, b.length);
    }

    public static int mismatch(int[] a, int aFrom, int aTo, int[] b, int bFrom, int bTo) {
        checkRanges(a.length, aFrom, aTo, b.length, bFrom, bTo);
        int length = Math.min(aTo - aFrom, bTo - bFrom);
        for (int i = 0; i < length; i++) {
            if (a[aFrom + i] != b[bFrom + i]) {
                return i;
            }
        }
        return aTo - aFrom == bTo - bFrom ? -1 : length;
    }

    public static boolean equals(int[] a, int aFrom, int aTo, int[] b, int bFrom, int bTo) {
        return mismatch(a, aFrom, aTo, b, bFrom, bTo) < 0;
    }

    public static int compare(int[] a, int[] b) {
        return a == b ? 0 : a == null ? -1 : b == null ? 1 : compare(a, 0, a.length, b, 0, b.length);
    }

    public static int compare(int[] a, int aFrom, int aTo, int[] b, int bFrom, int bTo) {
        int i = mismatch(a, aFrom, aTo, b, bFrom, bTo);
        return i >= 0 && i < Math.min(aTo - aFrom, bTo - bFrom)
                ? Integer.compare(a[aFrom + i], b[bFrom + i]) : (aTo - aFrom) - (bTo - bFrom);
    }

    public static int compareUnsigned(int[] a, int[] b) {
        return a == b ? 0 : a == null ? -1 : b == null ? 1 : compareUnsigned(a, 0, a.length, b, 0, b.length);
    }

    public static int compareUnsigned(int[] a, int aFrom, int aTo, int[] b, int bFrom, int bTo) {
        int i = mismatch(a, aFrom, aTo, b, bFrom, bTo);
        return i >= 0 && i < Math.min(aTo - aFrom, bTo - bFrom)
                ? Integer.compareUnsigned(a[aFrom + i], b[bFrom + i]) : (aTo - aFrom) - (bTo - bFrom);
    }

    public static int mismatch(long[] a, long[] b) {
        return mismatch(a, 0, a.length, b, 0, b.length);
    }

    public static int mismatch(long[] a, int aFrom, int aTo, long[] b, int bFrom, int bTo) {
        checkRanges(a.length, aFrom, aTo, b.length, bFrom, bTo);
        int length = Math.min(aTo - aFrom, bTo - bFrom);
        for (int i = 0; i < length; i++) {
            if (a[aFrom + i] != b[bFrom + i]) {
                return i;
            }
        }
        return aTo - aFrom == bTo - bFrom ? -1 : length;
    }

    public static boolean equals(long[] a, int aFrom, int aTo, long[] b, int bFrom, int bTo) {
        return mismatch(a, aFrom, aTo, b, bFrom, bTo) < 0;
    }

    public static int compare(long[] a, long[] b) {
        return a == b ? 0 : a == null ? -1 : b == null ? 1 : compare(a, 0, a.length, b, 0, b.length);
    }

    public static int compare(long[] a, int aFrom, int aTo, long[] b, int bFrom, int bTo) {
        int i = mismatch(a, aFrom, aTo, b, bFrom, bTo);
        return i >= 0 && i < Math.min(aTo - aFrom, bTo - bFrom)
                ? Long.compare(a[aFrom + i], b[bFrom + i]) : (aTo - aFrom) - (bTo - bFrom);
    }

    public static int compareUnsigned(long[] a, long[] b) {
        return a == b ? 0 : a == null ? -1 : b == null ? 1 : compareUnsigned(a, 0, a.length, b, 0, b.length);
    }

    public static int compareUnsigned(long[] a, int aFrom, int aTo, long[] b, int bFrom, int bTo) {
        int i = mismatch(a, aFrom, aTo, b, bFrom, bTo);
        return i >= 0 && i < Math.min(aTo - aFrom, bTo - bFrom)
                ? Long.compareUnsigned(a[aFrom + i], b[bFrom + i]) : (aTo - aFrom) - (bTo - bFrom);
    }

    public static int mismatch(float[] a, float[] b) {
        return mismatch(a, 0, a.length, b, 0, b.length);
    }

    public static int mismatch(float[] a, int aFrom, int aTo, float[] b, int bFrom, int bTo) {
        checkRanges(a.length, aFrom, aTo, b.length, bFrom, bTo);
        int length = Math.min(aTo - aFrom, bTo - bFrom);
        for (int i = 0; i < length; i++) {
            if (Float.compare(a[aFrom + i], b[bFrom + i]) != 0) {
                return i;
            }
        }
        return aTo - aFrom == bTo - bFrom ? -1 : length;
    }

    public static boolean equals(float[] a, int aFrom, int aTo, float[] b, int bFrom, int bTo) {
        return mismatch(a, aFrom, aTo, b, bFrom, bTo) < 0;
    }

    public static int compare(float[] a, float[] b) {
        return a == b ? 0 : a == null ? -1 : b == null ? 1 : compare(a, 0, a.length, b, 0, b.length);
    }

    public static int compare(float[] a, int aFrom, int aTo, float[] b, int bFrom, int bTo) {
        int i = mismatch(a, aFrom, aTo, b, bFrom, bTo);
        return i >= 0 && i < Math.min(aTo - aFrom, bTo - bFrom)
                ? Float.compare(a[aFrom + i], b[bFrom + i]) : (aTo - aFrom) - (bTo - bFrom);
    }

    public static int mismatch(double[] a, double[] b) {
        return mismatch(a, 0, a.length, b, 0, b.length);
    }

    public static int mismatch(double[] a, int aFrom, int aTo, double[] b, int bFrom, int bTo) {
        checkRanges(a.length, aFrom, aTo, b.length, bFrom, bTo);
        int length = Math.min(aTo - aFrom, bTo - bFrom);
        for (int i = 0; i < length; i++) {
            if (Double.compare(a[aFrom + i], b[bFrom + i]) != 0) {
                return i;
            }
        }
        return aTo - aFrom == bTo - bFrom ? -1 : length;
    }

    public static boolean equals(double[] a, int aFrom, int aTo, double[] b, int bFrom, int bTo) {
        return mismatch(a, aFrom, aTo, b, bFrom, bTo) < 0;
    }

    public static int compare(double[] a, double[] b) {
        return a == b ? 0 : a == null ? -1 : b == null ? 1 : compare(a, 0, a.length, b, 0, b.length);
    }

    public static int compare(double[] a, int aFrom, int aTo, double[] b, int bFrom, int bTo) {
        int i = mismatch(a, aFrom, aTo, b, bFrom, bTo);
        return i >= 0 && i < Math.min(aTo - aFrom, bTo - bFrom)
                ? Double.compare(a[aFrom + i], b[bFrom + i]) : (aTo - aFrom) - (bTo - bFrom);
    }

    public static int mismatch(Object[] a, Object[] b) {
        return mismatch(a, 0, a.length, b, 0, b.length);
    }

    public static int mismatch(Object[] a, int aFrom, int aTo, Object[] b, int bFrom, int bTo) {
        return mismatchBy(a, aFrom, aTo, b, bFrom, bTo, Objects::equals);
    }

    public static <T> int mismatch(T[] a, T[] b, Comparator<? super T> order) {
        return mismatch(a, 0, a.length, b, 0, b.length, order);
    }

    public static <T> int mismatch(T[] a, int aFrom, int aTo, T[] b, int bFrom, int bTo,
                                   Comparator<? super T> order) {
        Objects.requireNonNull(order);
        return mismatchBy(a, aFrom, aTo, b, bFrom, bTo, (x, y) -> x == y || order.compare(x, y) == 0);
    }

    public static boolean equals(Object[] a, int aFrom, int aTo, Object[] b, int bFrom, int bTo) {
        return mismatch(a, aFrom, aTo, b, bFrom, bTo) < 0;
    }

    public static <T> boolean equals(T[] a, T[] b, Comparator<? super T> order) {
        Objects.requireNonNull(order);
        return a == b || a != null && b != null && a.length == b.length
                && equals(a, 0, a.length, b, 0, b.length, order);
    }

    public static <T> boolean equals(T[] a, int aFrom, int aTo, T[] b, int bFrom, int bTo,
                                     Comparator<? super T> order) {
        Objects.requireNonNull(order);
        checkRanges(a.length, aFrom, aTo, b.length, bFrom, bTo);
        if (aTo - aFrom != bTo - bFrom) {
            return false;
        }
        for (int i = 0; i < aTo - aFrom; i++) {
            if (order.compare(a[aFrom + i], b[bFrom + i]) != 0) {
                return false;
            }
        }
        return true;
    }

    public static <T extends Comparable<? super T>> int compare(T[] a, T[] b) {
        return compare(a, b, nullsFirst());
    }

    public static <T extends Comparable<? super T>> int compare(T[] a, int aFrom, int aTo, T[] b, int bFrom,
                                                                int bTo) {
        return compare(a, aFrom, aTo, b, bFrom, bTo, nullsFirst());
    }

    public static <T> int compare(T[] a, T[] b, Comparator<? super T> order) {
        Objects.requireNonNull(order);
        return a == b ? 0 : a == null ? -1 : b == null ? 1 : compare(a, 0, a.length, b, 0, b.length, order);
    }

    public static <T> int compare(T[] a, int aFrom, int aTo, T[] b, int bFrom, int bTo,
                                  Comparator<? super T> order) {
        Objects.requireNonNull(order);
        checkRanges(a.length, aFrom, aTo, b.length, bFrom, bTo);
        int length = Math.min(aTo - aFrom, bTo - bFrom);
        for (int i = 0; i < length; i++) {
            T x = a[aFrom + i];
            T y = b[bFrom + i];
            int result = x == y ? 0 : order.compare(x, y);
            if (result != 0) {
                return result;
            }
        }
        return (aTo - aFrom) - (bTo - bFrom);
    }

    private static <T extends Comparable<? super T>> Comparator<T> nullsFirst() {
        return Comparator.nullsFirst(Comparator.<T>naturalOrder());
    }

    private static <T> int mismatchBy(T[] a, int aFrom, int aTo, T[] b, int bFrom, int bTo,
                                      BiPredicate<T, T> same) {
        checkRanges(a.length, aFrom, aTo, b.length, bFrom, bTo);
        int length = Math.min(aTo - aFrom, bTo - bFrom);
        for (int i = 0; i < length; i++) {
            if (!same.test(a[aFrom + i], b[bFrom + i])) {
                return i;
            }
        }
        return aTo - aFrom == bTo - bFrom ? -1 : length;
    }

    private static void checkRanges(int aLength, int aFrom, int aTo, int bLength, int bFrom, int bTo) {
        checkRange(aLength, aFrom, aTo);
        checkRange(bLength, bFrom, bTo);
    }

    private static void checkRange(int length, int from, int to) {
        if (from > to) {
            throw new IllegalArgumentException("fromIndex(" + from + ") > toIndex(" + to + ")");
        }
        if (from < 0 || to > length) {
            throw new ArrayIndexOutOfBoundsException(from < 0 ? from : to);
        }
    }
}
