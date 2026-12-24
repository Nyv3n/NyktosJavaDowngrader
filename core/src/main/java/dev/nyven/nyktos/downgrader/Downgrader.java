package dev.nyven.nyktos.downgrader;

import dev.nyven.nyktos.downgrader.internal.Conversion;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/** Converts compiled classes, so that they run on an older Java version. */
public final class Downgrader {

    private final Path input;
    private final Path output;
    private final JavaTarget target;
    private final List<Path> classPath;

    private Downgrader(Builder builder) {
        input = Objects.requireNonNull(builder.input, "input");
        output = Objects.requireNonNull(builder.output, "output");
        target = Objects.requireNonNull(builder.target, "target");
        classPath = List.copyOf(builder.classPath);
    }

    /**
     * Starts the setup of a conversion.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Converts the input. If something cannot be converted, nothing is written and the result holds
     * all problems.
     *
     * @return the result
     * @throws IOException              if a file cannot be read or written
     * @throws IllegalArgumentException if the output is the input, or a folder that is not empty
     */
    public DowngradeResult run() throws IOException {
        return new DowngradeResult(Conversion.run(input, output, target, classPath));
    }

    /** Collects the settings of a conversion. */
    public static final class Builder {

        private Path input;
        private Path output;
        private JavaTarget target;
        private final List<Path> classPath = new ArrayList<>();

        private Builder() {
        }

        /**
         * Sets what is converted. Required.
         *
         * @param input a jar or a folder with classes
         * @return this builder
         */
        public Builder input(Path input) {
            this.input = input;
            return this;
        }

        /**
         * Sets where the result is written. Required. It has the same form as the input: a jar for a
         * jar, a folder for a folder. An existing jar is replaced, a folder must be empty.
         *
         * @param output the jar or folder to write
         * @return this builder
         */
        public Builder output(Path output) {
            this.output = output;
            return this;
        }

        /**
         * Sets the Java version the result runs on. Required.
         *
         * @param target the Java version
         * @return this builder
         */
        public Builder target(JavaTarget target) {
            this.target = target;
            return this;
        }

        /**
         * Adds libraries that the input uses. They are only read.
         *
         * @param entries jars or folders with classes
         * @return this builder
         */
        public Builder classPath(Collection<Path> entries) {
            classPath.addAll(entries);
            return this;
        }

        /**
         * Finishes the setup.
         *
         * @return the conversion, ready to run
         * @throws NullPointerException if a required setting is missing
         */
        public Downgrader build() {
            return new Downgrader(this);
        }
    }
}
