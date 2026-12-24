package dev.nyven.nyktos.downgrader.runtime;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.util.Properties;

/** Replacements for {@link Properties}. */
@Replaces("java.util.Properties")
public final class PropertiesMethods {

    private PropertiesMethods() {
    }

    public static Properties create(int capacity) {
        if (capacity < 0) {
            throw new IllegalArgumentException();
        }
        return new Properties();
    }

    public static void storeToXML(Properties self, OutputStream out, String comment, Charset charset)
            throws IOException {
        self.storeToXML(out, comment, charset.name());
    }
}
