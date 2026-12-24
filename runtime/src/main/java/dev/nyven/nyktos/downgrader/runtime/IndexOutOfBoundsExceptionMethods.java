package dev.nyven.nyktos.downgrader.runtime;

/** Replacements for {@link IndexOutOfBoundsException}. */
@Replaces("java.lang.IndexOutOfBoundsException")
public final class IndexOutOfBoundsExceptionMethods {

    private IndexOutOfBoundsExceptionMethods() {
    }

    public static IndexOutOfBoundsException create(int index) {
        return new IndexOutOfBoundsException("Index out of range: " + index);
    }

    public static IndexOutOfBoundsException create(long index) {
        return new IndexOutOfBoundsException("Index out of range: " + index);
    }
}
