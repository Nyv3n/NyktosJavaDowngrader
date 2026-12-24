package dev.nyven.nyktos.downgrader.runtime;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.channels.ReadableByteChannel;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.stream.Stream;

/** Replacements for {@link Scanner}. */
@Replaces("java.util.Scanner")
public final class ScannerMethods {

    private ScannerMethods() {
    }

    public static Scanner create(File file, Charset charset) throws IOException {
        return new Scanner(file, charset.name());
    }

    public static Scanner create(Path file, Charset charset) throws IOException {
        return new Scanner(file, charset.name());
    }

    public static Scanner create(InputStream in, Charset charset) {
        return new Scanner(in, charset.name());
    }

    public static Scanner create(ReadableByteChannel in, Charset charset) {
        return new Scanner(in, charset.name());
    }

    @Difference("Reads all tokens at once.")
    public static Stream<String> tokens(Scanner self) {
        List<String> tokens = new ArrayList<>();
        while (self.hasNext()) {
            tokens.add(self.next());
        }
        return tokens.stream().onClose(self::close);
    }
}
