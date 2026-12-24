package dev.nyven.nyktos.downgrader.runtime;

/** Replacements for {@link Runtime}. */
@Replaces("java.lang.Runtime")
public final class RuntimeMethods {

    private RuntimeMethods() {
    }

    public static RuntimeVersion version() {
        return RuntimeVersion.current();
    }
}
