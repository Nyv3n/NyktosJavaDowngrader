package dev.nyven.nyktos.downgrader.gradle;

import org.gradle.api.provider.Property;
import org.gradle.api.provider.SetProperty;

/** The block {@code downgrader} of a build script. */
public interface DowngraderExtension extends ConversionSettings {

    /**
     * Returns the task whose jar is converted to {@link #getTarget()}. The default is {@code jar}.
     *
     * @return the property
     */
    Property<String> getJarTask();

    /**
     * Returns Java versions that get a jar of their own, next to the unchanged one. For each version there
     * is a task such as {@code downgradeJava16}. Cannot be combined with {@link #getTarget()}.
     *
     * @return the property
     */
    SetProperty<Integer> getSeparateTargets();
}
