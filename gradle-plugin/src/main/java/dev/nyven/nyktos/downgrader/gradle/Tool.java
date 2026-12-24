package dev.nyven.nyktos.downgrader.gradle;

import org.gradle.api.GradleException;
import org.gradle.process.ExecOperations;
import org.gradle.process.ExecResult;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** Starts the downgrader in its own process, because Gradle itself can run on an older Java version. */
final class Tool {

    private static final int PROBLEMS_FOUND = 1;

    private Tool() {
    }

    static void convert(File input, File output, ConversionSettings settings, File workFolder, ExecOperations exec)
            throws IOException {
        Path tool = workFolder.toPath().resolve("tool.jar");
        try (InputStream content = Tool.class.getResourceAsStream("tool.jar")) {
            Files.copy(content, tool, StandardCopyOption.REPLACE_EXISTING);
        }
        List<String> arguments = new ArrayList<>(Arrays.asList(
                "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8",
                "-jar", tool.toString(),
                "--target", settings.getTarget().get().toString(),
                "--input", input.getPath(),
                "--output", output.getPath(),
                "--class-path", settings.getClassPath().getFiles().stream()
                        .filter(File::exists).map(File::getPath).collect(Collectors.joining(File.pathSeparator)),
                "--package", settings.getReplacementPackage().get()));
        if (settings.getVirtualThreadsAsPlatformThreads().get()) {
            arguments.add("--virtual-threads");
        }
        if (settings.getSharedReplacements().isPresent()) {
            arguments.add("--shared-replacements");
            arguments.add(settings.getSharedReplacements().get().getAsFile().getPath());
        }
        // A class path can be too long for a command line.
        Path argumentFile = workFolder.toPath().resolve("arguments.txt");
        Files.write(argumentFile, arguments.stream().map(Tool::quote).collect(Collectors.toList()),
                StandardCharsets.UTF_8);

        ByteArrayOutputStream messages = new ByteArrayOutputStream();
        ExecResult result = exec.exec(process -> {
            process.setExecutable(settings.getLauncher().get().getExecutablePath().getAsFile());
            process.args("@" + argumentFile);
            process.setStandardOutput(messages);
            process.setErrorOutput(messages);
            process.setIgnoreExitValue(true);
        });
        String text = new String(messages.toByteArray(), StandardCharsets.UTF_8).trim();
        if (result.getExitValue() == PROBLEMS_FOUND) {
            throw new GradleException(output.getName() + " cannot be converted to Java "
                    + settings.getTarget().get() + ":\n" + text);
        }
        if (result.getExitValue() != 0) {
            throw new GradleException("The downgrader failed:\n" + text);
        }
    }

    private static String quote(String argument) {
        return '"' + argument.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
    }
}
