package dev.nyven.nyktos.downgrader.runtime;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.Charset;

/** Replacements for {@link PrintWriter}. */
@Replaces("java.io.PrintWriter")
public final class PrintWriterMethods {

    private PrintWriterMethods() {
    }

    public static PrintWriter create(OutputStream out, boolean autoFlush, Charset charset) {
        return new PrintWriter(new BufferedWriter(new OutputStreamWriter(out, charset)), autoFlush);
    }

    public static PrintWriter create(String file, Charset charset) throws IOException {
        return new PrintWriter(file, charset.name());
    }

    public static PrintWriter create(File file, Charset charset) throws IOException {
        return new PrintWriter(file, charset.name());
    }
}
