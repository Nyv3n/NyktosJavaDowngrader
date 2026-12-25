package dev.nyven.nyktos.downgrader.gradle;

import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Classpath;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.Nested;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.jvm.toolchain.JavaLauncher;

/** Settings shared by the {@code downgrader} block and the tasks. */
public interface ConversionSettings {

    /** {@return the target version: 8, 11, 16 or 17} */
    @Input
    Property<Integer> getTarget();

    /**
     * {@return the package for the replacement classes, unique to this jar} Defaults to {@code
     * <group>.<project>.jdk}.
     */
    @Input
    Property<String> getReplacementPackage();

    /** {@return whether virtual threads are replaced with platform threads} By default they are refused. */
    @Input
    Property<Boolean> getVirtualThreadsAsPlatformThreads();

    /** {@return another converted jar whose replacement types are used} */
    @InputFile
    @Optional
    @PathSensitive(PathSensitivity.NONE)
    RegularFileProperty getSharedReplacements();

    /** {@return the libraries of the jar} Defaults to the compile and runtime class path. */
    @Classpath
    ConfigurableFileCollection getClassPath();

    /** {@return the JDK 21 that runs the downgrader} */
    @Nested
    Property<JavaLauncher> getLauncher();
}
