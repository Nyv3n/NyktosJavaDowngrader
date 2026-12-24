package dev.nyven.nyktos.downgrader.runtime;

import java.io.File;
import java.lang.ProcessBuilder.Redirect;

/** Replacements for {@link Redirect}. */
@Replaces("java.lang.ProcessBuilder$Redirect")
public final class RedirectMethods {

    private RedirectMethods() {
    }

    public static Redirect DISCARD() {
        return Redirect.to(new File(System.getProperty("os.name").startsWith("Windows") ? "NUL" : "/dev/null"));
    }
}
