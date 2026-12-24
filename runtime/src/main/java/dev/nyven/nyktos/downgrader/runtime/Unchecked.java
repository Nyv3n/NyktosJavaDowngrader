package dev.nyven.nyktos.downgrader.runtime;

/** Throws checked exceptions where the signature does not allow them. */
final class Unchecked {

    private Unchecked() {
    }

    @SuppressWarnings("unchecked")
    static <T extends Throwable> RuntimeException rethrow(Throwable t) throws T {
        throw (T) t;
    }
}
