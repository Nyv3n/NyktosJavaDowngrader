package dev.nyven.nyktos.downgrader.gradle;

import org.gradle.api.provider.Property;
import org.gradle.api.provider.SetProperty;

/** The {@code downgrader} block. */
public interface DowngraderExtension extends ConversionSettings {

    /** {@return the task whose jar is converted} Defaults to {@code jar}. */
    Property<String> getJarTask();

    /**
     * {@return the versions to build separate jars for} Each gets a task, e.g. {@code downgradeJava16}.
     * Cannot be combined with {@link #getTarget()}.
     */
    SetProperty<Integer> getSeparateTargets();
}
