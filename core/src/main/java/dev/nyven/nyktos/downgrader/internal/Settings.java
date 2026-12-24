package dev.nyven.nyktos.downgrader.internal;

import dev.nyven.nyktos.downgrader.JavaTarget;

import java.nio.file.Path;
import java.util.List;

/**
 * The settings of one run.
 *
 * @param input                           the jar or folder to convert
 * @param output                          the jar or folder to write
 * @param target                          the Java version the result runs on
 * @param classPath                       the libraries the input uses
 * @param replacementPackage              the package for the replacements, or {@code null}
 * @param sharedReplacements              a converted jar whose replacement types are used, or {@code null}
 * @param virtualThreadsAsPlatformThreads whether ordinary threads may replace virtual threads
 */
public record Settings(Path input, Path output, JavaTarget target, List<Path> classPath, String replacementPackage,
                       Path sharedReplacements, boolean virtualThreadsAsPlatformThreads) {
}
