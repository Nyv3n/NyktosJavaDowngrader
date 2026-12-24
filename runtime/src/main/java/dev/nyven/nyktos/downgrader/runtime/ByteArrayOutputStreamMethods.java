package dev.nyven.nyktos.downgrader.runtime;

import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;

/** Replacements for {@link ByteArrayOutputStream}. */
@Replaces("java.io.ByteArrayOutputStream")
public final class ByteArrayOutputStreamMethods {

    private ByteArrayOutputStreamMethods() {
    }

    public static String toString(ByteArrayOutputStream self, Charset charset) {
        return new String(self.toByteArray(), charset);
    }

    public static void writeBytes(ByteArrayOutputStream self, byte[] bytes) {
        self.write(bytes, 0, bytes.length);
    }
}
