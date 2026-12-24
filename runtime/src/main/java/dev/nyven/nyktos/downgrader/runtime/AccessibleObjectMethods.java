package dev.nyven.nyktos.downgrader.runtime;

import java.lang.reflect.AccessibleObject;

/** Replacements for {@link AccessibleObject}. */
@Replaces("java.lang.reflect.AccessibleObject")
public final class AccessibleObjectMethods {

    private AccessibleObjectMethods() {
    }

    public static boolean trySetAccessible(AccessibleObject self) {
        self.setAccessible(true); // Java 8 has no modules that could forbid it
        return true;
    }
}
