package dev.nyven.nyktos.downgrader.internal;

import dev.nyven.nyktos.downgrader.JavaTarget;

import java.nio.file.Path;
import java.util.List;

/**
 * The settings of a conversion.
 *
 * @param input                           the jar or folder to convert
 * @param output                          the jar or folder to write
 * @param target                          the target version
 * @param classPath                       the libraries of the input
 * @param replacementPackage              the package for the replacements, or {@code null}
 * @param sharedReplacements              the jar with shared replacement types, or {@code null}
 * @param virtualThreadsAsPlatformThreads whether virtual threads are replaced
 */
public record Settings(Path input, Path output, JavaTarget target, List<Path> classPath, String replacementPackage,
                       Path sharedReplacements, boolean virtualThreadsAsPlatformThreads) {
}
