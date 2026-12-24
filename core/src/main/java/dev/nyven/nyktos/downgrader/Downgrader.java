package dev.nyven.nyktos.downgrader;

import dev.nyven.nyktos.downgrader.internal.Conversion;
import dev.nyven.nyktos.downgrader.internal.Settings;
import dev.nyven.nyktos.downgrader.internal.SupportTable;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/** Converts compiled classes, so that they run on an older Java version. */
public final class Downgrader {

    private final Settings settings;

    private Downgrader(Builder builder) {
        settings = new Settings(Objects.requireNonNull(builder.input, "input"),
                Objects.requireNonNull(builder.output, "output"),
                Objects.requireNonNull(builder.target, "target"),
                List.copyOf(builder.classPath), builder.replacementPackage, builder.sharedReplacements,
                builder.virtualThreadsAsPlatformThreads);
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
        return new DowngradeResult(Conversion.run(settings));
    }

    /**
     * Lists what is missing on a target, limited to the module {@code java.base}. Only that module has
     * replacements.
     *
     * @param target the Java version
     * @return the missing classes and members, sorted by class
     * @throws IOException if the running JDK cannot be read
     */
    public static List<SupportEntry> supportTable(JavaTarget target) throws IOException {
        return SupportTable.create(target);
    }

    /** Collects the settings of a conversion. */
    public static final class Builder {

        private Path input;
        private Path output;
        private JavaTarget target;
        private final List<Path> classPath = new ArrayList<>();
        private String replacementPackage;
        private Path sharedReplacements;
        private boolean virtualThreadsAsPlatformThreads;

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
         * Sets the package for the classes that replace missing JDK classes and methods. They are copied
         * into the output, so the package must belong to this output alone. Required as soon as one is
         * needed.
         *
         * @param name the package, such as {@code com.example.mod.jdk}
         * @return this builder
         * @throws IllegalArgumentException if this is not a package name
         */
        public Builder replacementPackage(String name) {
            if (!name.matches("[A-Za-z_][A-Za-z0-9_]*(\\.[A-Za-z_][A-Za-z0-9_]*)*")) {
                throw new IllegalArgumentException("Not a package name: " + name);
            }
            replacementPackage = name;
            return this;
        }

        /**
         * Uses the replacement types of another converted jar, such as a library, instead of own copies.
         * Only needed if both jars exchange objects of such a type, for example a {@code HexFormat}.
         *
         * @param convertedJar a jar converted for the same target
         * @return this builder
         */
        public Builder sharedReplacements(Path convertedJar) {
            sharedReplacements = convertedJar;
            return this;
        }

        /**
         * Allows virtual threads and replaces them by ordinary daemon threads. The code works the same,
         * but thousands of such threads are expensive. Without this, virtual threads are refused.
         *
         * @param allowed whether to replace them
         * @return this builder
         */
        public Builder virtualThreadsAsPlatformThreads(boolean allowed) {
            virtualThreadsAsPlatformThreads = allowed;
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
