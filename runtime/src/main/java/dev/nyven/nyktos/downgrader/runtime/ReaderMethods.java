package dev.nyven.nyktos.downgrader.runtime;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.util.Objects;

/** Replacements for {@link Reader}. */
@Replaces("java.io.Reader")
public final class ReaderMethods {

    private ReaderMethods() {
    }

    public static long transferTo(Reader self, Writer out) throws IOException {
        Objects.requireNonNull(out, "out");
        char[] buffer = new char[8192];
        long total = 0;
        for (int count = self.read(buffer); count >= 0; count = self.read(buffer)) {
            out.write(buffer, 0, count);
            total += count;
        }
        return total;
    }

    public static Reader nullReader() {
        return new Reader() {
            private boolean closed;

            @Override
            public int read(char[] target, int offset, int length) throws IOException {
                checkOpen();
                ObjectsMethods.checkFromIndexSize(offset, length, target.length);
                return length == 0 ? 0 : -1;
            }

            @Override
            public boolean ready() throws IOException {
                checkOpen();
                return false;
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
