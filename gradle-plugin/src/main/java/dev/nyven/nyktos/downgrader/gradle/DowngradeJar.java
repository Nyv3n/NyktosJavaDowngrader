package dev.nyven.nyktos.downgrader.gradle;

import org.gradle.api.DefaultTask;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.tasks.CacheableTask;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.process.ExecOperations;

import javax.inject.Inject;

import java.io.IOException;

/** Converts one jar and writes the result to another file. */
@CacheableTask
public abstract class DowngradeJar extends DefaultTask implements ConversionSettings {

    /**
     * Returns the jar to convert.
     *
     * @return the property
     */
    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    public abstract RegularFileProperty getInputJar();

    /**
     * Returns the jar to write.
     *
     * @return the property
     */
    @OutputFile
    public abstract RegularFileProperty getOutputJar();

    /**
     * Starts programs. Given by Gradle.
     *
     * @return the service
     */
    @Inject
    protected abstract ExecOperations getExecOperations();

    /**
     * Converts the jar.
     *
     * @throws IOException if a file cannot be read or written
     */
    @TaskAction
    public void convert() throws IOException {
        Tool.convert(getInputJar().get().getAsFile(), getOutputJar().get().getAsFile(), this, getTemporaryDir(),
                getExecOperations());
    }
}
