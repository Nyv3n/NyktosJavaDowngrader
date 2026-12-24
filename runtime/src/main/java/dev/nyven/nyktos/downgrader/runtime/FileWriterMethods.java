package dev.nyven.nyktos.downgrader.runtime;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.Charset;

/** Replacements for {@link FileWriter}. */
@Replaces("java.io.FileWriter")
public final class FileWriterMethods {

    private FileWriterMethods() {
    }

    public static FileWriter create(File file, Charset charset) throws IOException {
        return new CharsetFileWriter(file, charset, false);
    }

    public static FileWriter create(File file, Charset charset, boolean append) throws IOException {
        return new CharsetFileWriter(file, charset, append);
    }

    public static FileWriter create(String file, Charset charset) throws IOException {
        return new CharsetFileWriter(new File(file), charset, false);
    }

    public static FileWriter create(String file, Charset charset, boolean append) throws IOException {
        return new CharsetFileWriter(new File(file), charset, append);
    }

    /** The old class knows only the default charset, so this one writes the file through its own writer. */
    private static final class CharsetFileWriter extends FileWriter {

        private final OutputStreamWriter writer;

        CharsetFileWriter(File file, Charset charset, boolean append) throws IOException {
            super(file, append);
            writer = new OutputStreamWriter(new FileOutputStream(file, true), charset);
        }

        @Override
        public String getEncoding() {
            return writer.getEncoding();
        }

        @Override
        public void write(int c) throws IOException {
            writer.write(c);
        }

        @Override
        public void write(char[] source, int offset, int length) throws IOException {
            writer.write(source, offset, length);
        }

        @Override
        public void write(String source, int offset, int length) throws IOException {
            writer.write(source, offset, length);
        }

        @Override
        public Writer append(CharSequence text) throws IOException {
            writer.append(text);
            return this;
        }

        @Override
        public Writer append(CharSequence text, int start, int end) throws IOException {
            writer.append(text, start, end);
            return this;
        }

        @Override
        public void flush() throws IOException {
            writer.flush();
        }

        @Override
        public void close() throws IOException {
            try (Writer other = writer) {
                super.close();
            }
        }
    }
}
