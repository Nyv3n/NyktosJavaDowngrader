package dev.nyven.nyktos.downgrader.runtime;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.util.Objects;

/** Replacements for {@link Files}. */
@Replaces("java.nio.file.Files")
public final class FilesMethods {

    private FilesMethods() {
    }

    public static String readString(Path file) throws IOException {
        return readString(file, StandardCharsets.UTF_8);
    }

    public static String readString(Path file, Charset charset) throws IOException {
        // A decoder reports malformed input, new String(...) would replace it silently.
        return charset.newDecoder().decode(ByteBuffer.wrap(Files.readAllBytes(file))).toString();
    }

    public static Path writeString(Path file, CharSequence text, OpenOption... options) throws IOException {
        return writeString(file, text, StandardCharsets.UTF_8, options);
    }

    public static Path writeString(Path file, CharSequence text, Charset charset, OpenOption... options)
            throws IOException {
        ByteBuffer encoded = charset.newEncoder().encode(CharBuffer.wrap(Objects.requireNonNull(text)));
        byte[] bytes = new byte[encoded.remaining()];
        encoded.get(bytes);
        return Files.write(file, bytes, options);
    }

    public static long mismatch(Path a, Path b) throws IOException {
        if (Files.isSameFile(a, b)) {
            return -1;
        }
        try (InputStream first = new BufferedInputStream(Files.newInputStream(a));
             InputStream second = new BufferedInputStream(Files.newInputStream(b))) {
            for (long position = 0; ; position++) {
                int value = first.read();
                if (value != second.read()) {
                    return position;
                }
                if (value < 0) {
                    return -1;
                }
            }
        }
    }
}
