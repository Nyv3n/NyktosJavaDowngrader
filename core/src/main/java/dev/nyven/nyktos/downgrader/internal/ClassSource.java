package dev.nyven.nyktos.downgrader.internal;

import java.io.IOException;

/** Finds classes that are neither in the JDK nor in the input. */
@FunctionalInterface
interface ClassSource {

    /** Returns the class with this internal name, or {@code null} if there is none. */
    ClassInfo find(String name) throws IOException;
}
