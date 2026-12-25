package dev.nyven.nyktos.downgrader.internal;

import java.io.IOException;

/** Looks up library classes. */
@FunctionalInterface
interface ClassSource {

    /** Finds a class by internal name. Returns {@code null} if there is none. */
    ClassInfo find(String name) throws IOException;
}
