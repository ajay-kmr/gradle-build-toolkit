package dev.gradle.toolkit.project.environmentconfig;

import org.gradle.api.Plugin;
import org.gradle.api.Project;

/**
 * Merges base and environment-specific configuration.
 */
public final class EnvironmentConfigPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        EnvironmentConfigExtension extension =
                project.getExtensions().create("environmentConfig", EnvironmentConfigExtension.class);
        extension.getEnvironment().convention(project.getProviders().gradleProperty("environment"));
        extension.getConfigDirectory().convention(project.getLayout().getProjectDirectory().dir("config"));
        extension.getBaseName().convention("application");
        extension.getAllowBooleanWords().convention(false);
        extension.getOutputDirectory().convention(project.getLayout().getBuildDirectory().dir("environment"));
        project.getTasks().register("generateEnvironmentConfig", GenerateEnvironmentConfig.class, task -> {
            task.setGroup("build");
            task.setDescription("Merges base configuration with that of the selected environment.");
            task.getEnvironment().set(extension.getEnvironment());
            task.getConfigDirectory().set(extension.getConfigDirectory());
            task.getBaseName().set(extension.getBaseName());
            task.getAllowBooleanWords().set(extension.getAllowBooleanWords());
            task.getOutputDirectory().set(extension.getOutputDirectory());
        });
    }
}
