package dev.nyven.nyktos.downgrader.runtime;

/** Replaces {@code java.lang.MatchException}. */
@ReplacesType("java.lang.MatchException")
public final class MatchException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public MatchException(String message, Throwable cause) {
        super(message, cause);
    }
}
