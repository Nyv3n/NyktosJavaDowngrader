package dev.nyven.nyktos.downgrader.runtime;

import java.util.NoSuchElementException;

/** Replacements for {@link NoSuchElementException}. */
@Replaces("java.util.NoSuchElementException")
public final class NoSuchElementExceptionMethods {

    private NoSuchElementExceptionMethods() {
    }

    public static NoSuchElementException create(String message, Throwable cause) {
        NoSuchElementException exception = new NoSuchElementException(message);
        exception.initCause(cause);
        return exception;
    }

    public static NoSuchElementException create(Throwable cause) {
        NoSuchElementException exception = new NoSuchElementException(cause == null ? null : cause.toString());
        exception.initCause(cause);
        return exception;
    }
}
