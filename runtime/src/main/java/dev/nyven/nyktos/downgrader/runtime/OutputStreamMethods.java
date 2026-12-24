package dev.nyven.nyktos.downgrader.runtime;

import java.io.IOException;
import java.io.OutputStream;

/** Replacements for {@link OutputStream}. */
@Replaces("java.io.OutputStream")
public final class OutputStreamMethods {

    private OutputStreamMethods() {
    }

    public static OutputStream nullOutputStream() {
        return new OutputStream() {
            private boolean closed;

            @Override
            public void write(int b) throws IOException {
                if (closed) {
                    throw new IOException("Stream closed");
                }
            }

            @Override
            public void close() {
                closed = true;
            }
        };
    }
}
