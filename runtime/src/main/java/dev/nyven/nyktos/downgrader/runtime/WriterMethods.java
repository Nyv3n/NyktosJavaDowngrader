package dev.nyven.nyktos.downgrader.runtime;

import java.io.IOException;
import java.io.Writer;

/** Replacements for {@link Writer}. */
@Replaces("java.io.Writer")
public final class WriterMethods {

    private WriterMethods() {
    }

    public static Writer nullWriter() {
        return new Writer() {
            private boolean closed;

            @Override
            public void write(char[] source, int offset, int length) throws IOException {
                checkOpen();
                ObjectsMethods.checkFromIndexSize(offset, length, source.length);
            }

            @Override
            public void flush() throws IOException {
                checkOpen();
            }

            @Override
            public void close() {
                closed = true;
            }

            private void checkOpen() throws IOException {
                if (closed) {
                    throw new IOException("Stream closed");
                }
            }
        };
    }
}
