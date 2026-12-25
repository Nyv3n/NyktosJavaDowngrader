package dev.nyven.nyktos.downgrader.gradle;

import org.gradle.api.Action;
import org.gradle.api.Task;
import org.gradle.api.tasks.bundling.AbstractArchiveTask;
import org.gradle.process.ExecOperations;

import javax.inject.Inject;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * Converts the jar at the end of its task, so that later tasks such as {@code remapJar} use the converted
 * one.
 */
public abstract class ConvertInPlace implements Action<Task>, ConversionSettings {

    /** {@return the service that starts processes} */
    @Inject
    protected abstract ExecOperations getExecOperations();

    @Override
    public void execute(Task task) {
        File jar = ((AbstractArchiveTask) task).getArchiveFile().get().getAsFile();
        File original = new File(task.getTemporaryDir(), "original.jar");
        try {
            // A failed conversion must not leave the unconverted jar behind.
            Files.move(jar.toPath(), original.toPath(), StandardCopyOption.REPLACE_EXISTING);
            Tool.convert(original, jar, this, task.getTemporaryDir(), getExecOperations());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
