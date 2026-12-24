package dev.nyven.nyktos.downgrader.runtime;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.Charset;

/** Replacements for {@link FileReader}. */
@Replaces("java.io.FileReader")
public final class FileReaderMethods {

    private FileReaderMethods() {
    }

    public static FileReader create(File file, Charset charset) throws IOException {
        return new CharsetFileReader(file, charset);
    }

    public static FileReader create(String file, Charset charset) throws IOException {
        return new CharsetFileReader(new File(file), charset);
    }

    /** The old class knows only the default charset, so this one reads the file through its own reader. */
    private static final class CharsetFileReader extends FileReader {

        private final InputStreamReader reader;

        CharsetFileReader(File file, Charset charset) throws IOException {
            super(file);
            reader = new InputStreamReader(new FileInputStream(file), charset);
        }

        @Override
        public String getEncoding() {
            return reader.getEncoding();
        }

        @Override
        public int read() throws IOException {
            return reader.read();
        }

        @Override
        public int read(char[] target, int offset, int length) throws IOException {
            return reader.read(target, offset, length);
        }

        @Override
        public boolean ready() throws IOException {
            return reader.ready();
        }

        @Override
        public void close() throws IOException {
            try (Reader other = reader) {
                super.close();
            }
        }
    }
}
