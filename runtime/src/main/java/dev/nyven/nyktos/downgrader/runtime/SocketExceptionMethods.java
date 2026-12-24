package dev.nyven.nyktos.downgrader.runtime;

import java.net.SocketException;

/** Replacements for {@link SocketException}. */
@Replaces("java.net.SocketException")
public final class SocketExceptionMethods {

    private SocketExceptionMethods() {
    }

    public static SocketException create(String message, Throwable cause) {
        SocketException exception = new SocketException(message);
        exception.initCause(cause);
        return exception;
    }

    public static SocketException create(Throwable cause) {
        SocketException exception = new SocketException(cause == null ? null : cause.toString());
        exception.initCause(cause);
        return exception;
    }
}
