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
 * Runs at the end of a jar task and converts its jar. Every later task, such as one that changes the
 * names for a mod loader, gets the converted jar.
 */
public abstract class ConvertInPlace implements Action<Task>, ConversionSettings {

    /**
     * Starts programs. Given by Gradle.
     *
     * @return the service
     */
    @Inject
    protected abstract ExecOperations getExecOperations();

    @Override
    public void execute(Task task) {
        File jar = ((AbstractArchiveTask) task).getArchiveFile().get().getAsFile();
        File original = new File(task.getTemporaryDir(), "original.jar");
        try {
            // If the conversion fails, no unconverted jar is left that somebody could ship.
            Files.move(jar.toPath(), original.toPath(), StandardCopyOption.REPLACE_EXISTING);
            Tool.convert(original, jar, this, task.getTemporaryDir(), getExecOperations());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
