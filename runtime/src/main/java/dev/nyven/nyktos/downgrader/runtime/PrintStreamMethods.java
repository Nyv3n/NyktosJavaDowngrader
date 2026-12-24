package dev.nyven.nyktos.downgrader.runtime;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.io.UnsupportedEncodingException;
import java.nio.charset.Charset;

/** Replacements for {@link PrintStream}. */
@Replaces("java.io.PrintStream")
public final class PrintStreamMethods {

    private PrintStreamMethods() {
    }

    public static PrintStream create(OutputStream out, boolean autoFlush, Charset charset) {
        try {
            return new PrintStream(out, autoFlush, charset.name());
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    public static PrintStream create(String file, Charset charset) throws IOException {
        return new PrintStream(file, charset.name());
    }

    public static PrintStream create(File file, Charset charset) throws IOException {
        return new PrintStream(file, charset.name());
    }

    public static void writeBytes(PrintStream self, byte[] bytes) {
        self.write(bytes, 0, bytes.length);
    }
}
