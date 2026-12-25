package dev.nyven.nyktos.downgrader.runtime;

import java.util.Objects;
import java.util.ResourceBundle;
import java.util.logging.Logger;

/** Replacements for newer methods of {@link System}. */
@Replaces("java.lang.System")
@Difference("The messages always go to java.util.logging.")
public final class SystemMethods {

    private SystemMethods() {
    }

    public static SystemLogger getLogger(String name) {
        return new SystemLoggerImpl(Logger.getLogger(Objects.requireNonNull(name)), null);
    }

    public static SystemLogger getLogger(String name, ResourceBundle bundle) {
        return new SystemLoggerImpl(Logger.getLogger(Objects.requireNonNull(name)), Objects.requireNonNull(bundle));
    }
}
