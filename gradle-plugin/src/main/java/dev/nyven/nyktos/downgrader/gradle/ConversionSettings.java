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

/** The settings of a conversion. */
public interface ConversionSettings {

    /**
     * Returns the Java version the result runs on: 8, 11, 16 or 17.
     *
     * @return the property
     */
    @Input
    Property<Integer> getTarget();

    /**
     * Returns the package for the classes that replace what is missing in the JDK of the target. It must
     * belong to this jar alone. The default is made of the group and name of the project.
     *
     * @return the property
     */
    @Input
    Property<String> getReplacementPackage();

    /**
     * Returns whether virtual threads are replaced by ordinary threads. Without this they are refused.
     *
     * @return the property
     */
    @Input
    Property<Boolean> getVirtualThreadsAsPlatformThreads();

    /**
     * Returns another converted jar whose replacement types are used.
     *
     * @return the property
     */
    @InputFile
    @Optional
    @PathSensitive(PathSensitivity.NONE)
    RegularFileProperty getSharedReplacements();

    /**
     * Returns the libraries the jar uses. The default is the compile and runtime class path of the project.
     *
     * @return the files
     */
    @Classpath
    ConfigurableFileCollection getClassPath();

    /**
     * Returns the Java that runs the downgrader. It must be a JDK 21.
     *
     * @return the property
     */
    @Nested
    Property<JavaLauncher> getLauncher();
}
