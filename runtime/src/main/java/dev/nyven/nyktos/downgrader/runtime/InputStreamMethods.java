package dev.nyven.nyktos.downgrader.runtime;

import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Objects;

/** Replacements for {@link InputStream}. */
@Replaces("java.io.InputStream")
public final class InputStreamMethods {

    private static final int BUFFER_SIZE = 8192;

    private InputStreamMethods() {
    }

    public static byte[] readAllBytes(InputStream self) throws IOException {
        return readNBytes(self, Integer.MAX_VALUE);
    }

    public static byte[] readNBytes(InputStream self, int length) throws IOException {
        if (length < 0) {
            throw new IllegalArgumentException("len < 0");
        }
        ByteArrayOutputStream result = new ByteArrayOutputStream();
        byte[] buffer = new byte[Math.min(length, BUFFER_SIZE)];
        int remaining = length;
        while (remaining > 0) {
            int count = self.read(buffer, 0, Math.min(remaining, buffer.length));
            if (count < 0) {
                break;
            }
            result.write(buffer, 0, count);
            remaining -= count;
        }
        return result.toByteArray();
    }

    public static int readNBytes(InputStream self, byte[] target, int offset, int length) throws IOException {
        ObjectsMethods.checkFromIndexSize(offset, length, target.length);
        int read = 0;
        while (read < length) {
            int count = self.read(target, offset + read, length - read);
            if (count < 0) {
                break;
            }
            read += count;
        }
        return read;
    }

    public static void skipNBytes(InputStream self, long length) throws IOException {
        long remaining = length;
        while (remaining > 0) {
            long skipped = self.skip(remaining);
            if (skipped < 0 || skipped > remaining) {
                throw new IOException("Unable to skip exactly");
            }
            if (skipped == 0) {
                if (self.read() < 0) {
                    throw new EOFException();
                }
                skipped = 1;
            }
            remaining -= skipped;
        }
    }

    public static long transferTo(InputStream self, OutputStream out) throws IOException {
        Objects.requireNonNull(out, "out");
        byte[] buffer = new byte[BUFFER_SIZE];
        long total = 0;
        for (int count = self.read(buffer); count >= 0; count = self.read(buffer)) {
            out.write(buffer, 0, count);
            total += count;
        }
        return total;
    }

    public static InputStream nullInputStream() {
        return new InputStream() {
            private boolean closed;

            @Override
            public int read() throws IOException {
                checkOpen();
                return -1;
            }

            @Override
            public int available() throws IOException {
                checkOpen();
                return 0;
            }

            @Override
            public long skip(long n) throws IOException {
                checkOpen();
                return 0;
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
