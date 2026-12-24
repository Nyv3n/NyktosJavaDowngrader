package dev.nyven.nyktos.downgrader.runtime;

import java.lang.ref.Reference;

/** Replacements for {@link Reference}. */
@Replaces("java.lang.ref.Reference")
public final class ReferenceMethods {

    private static volatile boolean never;
    private static volatile Object sink;

    private ReferenceMethods() {
    }

    public static void reachabilityFence(Object object) {
        if (never) { // never true, but the compiler cannot know it and must keep the object
            sink = object;
        }
    }
}
