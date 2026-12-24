package dev.nyven.nyktos.downgrader.gradle;

import org.gradle.api.InvalidUserDataException;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.file.RegularFile;
import org.gradle.api.plugins.JavaPlugin;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.ClasspathNormalizer;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.tasks.SourceSetContainer;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.tasks.bundling.AbstractArchiveTask;
import org.gradle.jvm.toolchain.JavaLanguageVersion;
import org.gradle.jvm.toolchain.JavaToolchainService;
import org.gradle.language.base.plugins.LifecycleBasePlugin;

import java.util.Locale;

/** Converts the jar of a Java project to an older Java version whenever it is built. */
public final class DowngraderPlugin implements Plugin<Project> {

    private static final int TOOL_JAVA_VERSION = 21;

    @Override
    public void apply(Project project) {
        project.getPluginManager().apply(JavaPlugin.class);
        DowngraderExtension extension = project.getExtensions().create("downgrader", DowngraderExtension.class);
        setDefaults(project, extension);
        project.afterEvaluate(evaluated -> addConversions(evaluated, extension));
    }

    private static void setDefaults(Project project, DowngraderExtension extension) {
        extension.getJarTask().convention(JavaPlugin.JAR_TASK_NAME);
        extension.getVirtualThreadsAsPlatformThreads().convention(false);
        extension.getReplacementPackage().convention(project.provider(() -> defaultPackage(project)));
        JavaToolchainService toolchains = project.getExtensions().getByType(JavaToolchainService.class);
        extension.getLauncher().convention(toolchains.launcherFor(spec ->
                spec.getLanguageVersion().set(JavaLanguageVersion.of(TOOL_JAVA_VERSION))));
        SourceSet main = project.getExtensions().getByType(SourceSetContainer.class)
                .getByName(SourceSet.MAIN_SOURCE_SET_NAME);
        extension.getClassPath().from(main.getCompileClasspath(),
                project.getConfigurations().named(main.getRuntimeClasspathConfigurationName()));
    }

    /** Makes a package of group and name, such as {@code com.example.my_mod.jdk}. */
    private static String defaultPackage(Project project) {
        String name = project.getGroup() + "." + project.getName() + ".jdk";
        return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.]", "_")
                .replaceAll("\\.{2,}", ".").replaceAll("^\\.", "").replaceAll("(^|\\.)([0-9])", "$1_$2");
    }

    private static void addConversions(Project project, DowngraderExtension extension) {
        boolean hasSeparateTargets = !extension.getSeparateTargets().get().isEmpty();
        if (extension.getTarget().isPresent() == hasSeparateTargets) {
            throw new InvalidUserDataException("Set either downgrader.target or downgrader.separateTargets, for"
                    + " example: downgrader { target = 16 }");
        }
        TaskProvider<AbstractArchiveTask> jar =
                project.getTasks().named(extension.getJarTask().get(), AbstractArchiveTask.class);
        if (hasSeparateTargets) {
            extension.getSeparateTargets().get().forEach(target -> addSeparateJar(project, extension, jar, target));
        } else {
            jar.configure(task -> convertInPlace(project, extension, task));
        }
    }

    private static void convertInPlace(Project project, DowngraderExtension extension, AbstractArchiveTask jar) {
        ConvertInPlace conversion = project.getObjects().newInstance(ConvertInPlace.class);
        copySettings(extension, conversion);
        conversion.getTarget().set(extension.getTarget());
        jar.getInputs().property("downgrader.target", conversion.getTarget());
        jar.getInputs().property("downgrader.package", conversion.getReplacementPackage());
        jar.getInputs().property("downgrader.virtualThreads", conversion.getVirtualThreadsAsPlatformThreads());
        jar.getInputs().files(conversion.getSharedReplacements()).withPropertyName("downgrader.sharedReplacements")
                .optional();
        jar.getInputs().files(conversion.getClassPath()).withPropertyName("downgrader.classPath")
                .withNormalizer(ClasspathNormalizer.class);
        jar.doLast(conversion);
    }

    private static void addSeparateJar(Project project, DowngraderExtension extension,
                                       TaskProvider<AbstractArchiveTask> jar, int target) {
        TaskProvider<DowngradeJar> task = project.getTasks().register("downgradeJava" + target, DowngradeJar.class,
                downgrade -> {
                    downgrade.setGroup(LifecycleBasePlugin.BUILD_GROUP);
                    downgrade.setDescription("Converts the jar to Java " + target + ".");
                    copySettings(extension, downgrade);
                    downgrade.getTarget().set(target);
                    downgrade.getInputJar().set(jar.flatMap(AbstractArchiveTask::getArchiveFile));
                    downgrade.getOutputJar().set(separateFile(jar, target));
                });
        project.getTasks().named(LifecycleBasePlugin.ASSEMBLE_TASK_NAME, assemble -> assemble.dependsOn(task));
    }

    private static Provider<RegularFile> separateFile(TaskProvider<AbstractArchiveTask> jar, int target) {
        return jar.flatMap(task -> task.getDestinationDirectory().file(task.getArchiveFileName()
                .map(name -> name.replaceAll("\\.jar$", "") + "-java" + target + ".jar")));
    }

    private static void copySettings(ConversionSettings from, ConversionSettings to) {
        to.getReplacementPackage().set(from.getReplacementPackage());
        to.getVirtualThreadsAsPlatformThreads().set(from.getVirtualThreadsAsPlatformThreads());
        to.getSharedReplacements().set(from.getSharedReplacements());
        to.getClassPath().from(from.getClassPath());
        to.getLauncher().set(from.getLauncher());
    }
}
