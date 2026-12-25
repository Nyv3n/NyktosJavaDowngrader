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

/** Converts compiled classes to an older Java version. */
public final class Downgrader {

    private final Settings settings;

    private Downgrader(Builder builder) {
        settings = new Settings(Objects.requireNonNull(builder.input, "input"),
                Objects.requireNonNull(builder.output, "output"),
                Objects.requireNonNull(builder.target, "target"),
                List.copyOf(builder.classPath), builder.replacementPackage, builder.sharedReplacements,
                builder.virtualThreadsAsPlatformThreads);
    }

    /** {@return a builder for a new conversion} */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Runs the conversion. Nothing is written if there are problems.
     *
     * @return the result
     * @throws IOException              if a file cannot be read or written
     * @throws IllegalArgumentException if the output is the input or a non-empty folder
     */
    public DowngradeResult run() throws IOException {
        return new DowngradeResult(Conversion.run(settings));
    }

    /**
     * Lists the parts of {@code java.base} that are missing on a target.
     *
     * @param target the target
     * @return the missing classes and members, sorted by class
     * @throws IOException if the running JDK cannot be read
     */
    public static List<SupportEntry> supportTable(JavaTarget target) throws IOException {
        return SupportTable.create(target);
    }

    /** Builds a {@link Downgrader}. Input, output and target are required. */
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
         * Sets the input.
         *
         * @param input a jar or a class folder
         * @return this builder
         */
        public Builder input(Path input) {
            this.input = input;
            return this;
        }

        /**
         * Sets the output. Must be a jar if the input is a jar, otherwise a folder. An existing jar is
         * overwritten.
         *
         * @param output the jar, or an empty or new folder
         * @return this builder
         */
        public Builder output(Path output) {
            this.output = output;
            return this;
        }

        /**
         * Sets the target version.
         *
         * @param target the Java version the output runs on
         * @return this builder
         */
        public Builder target(JavaTarget target) {
            this.target = target;
            return this;
        }

        /**
         * Adds the libraries the input was compiled against.
         *
         * @param entries jars or class folders
         * @return this builder
         */
        public Builder classPath(Collection<Path> entries) {
            classPath.addAll(entries);
            return this;
        }

        /**
         * Sets the package for the replacement classes copied into the output. Required if any are needed. No
         * other jar may use the same package.
         *
         * @param name the package, e.g. {@code com.example.mod.jdk}
         * @return this builder
         * @throws IllegalArgumentException if the name is not a valid package
         */
        public Builder replacementPackage(String name) {
            if (!name.matches("[A-Za-z_][A-Za-z0-9_]*(\\.[A-Za-z_][A-Za-z0-9_]*)*")) {
                throw new IllegalArgumentException("Not a package name: " + name);
            }
            replacementPackage = name;
            return this;
        }

        /**
         * Uses the replacement types of another converted jar instead of copying them. Needed if both jars
         * exchange objects of such a type, e.g. {@code HexFormat}.
         *
         * @param convertedJar a jar converted to the same target
         * @return this builder
         */
        public Builder sharedReplacements(Path convertedJar) {
            sharedReplacements = convertedJar;
            return this;
        }

        /**
         * Replaces virtual threads with platform threads. By default they are refused.
         *
         * @param allowed whether to replace them
         * @return this builder
         */
        public Builder virtualThreadsAsPlatformThreads(boolean allowed) {
            virtualThreadsAsPlatformThreads = allowed;
            return this;
        }

        /**
         * Creates the conversion.
         *
         * @return the conversion
         * @throws NullPointerException if a required setting is missing
         */
        public Downgrader build() {
            return new Downgrader(this);
        }
    }
}
