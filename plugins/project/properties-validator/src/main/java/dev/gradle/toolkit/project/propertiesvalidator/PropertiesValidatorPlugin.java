package dev.gradle.toolkit.project.propertiesvalidator;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.tasks.TaskProvider;

/**
 * Validates properties files.
 */
public final class PropertiesValidatorPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        PropertiesValidatorExtension extension =
                project.getExtensions().create("propertiesValidator", PropertiesValidatorExtension.class);
        TaskProvider<ValidateProperties> validate =
                project.getTasks().register("validateProperties", ValidateProperties.class, task -> {
                    task.setGroup("verification");
                    task.setDescription("Checks properties files for required keys and valid values.");
                    task.getSources().from(extension.getSources());
                    task.getRequiredKeys().set(extension.getRequiredKeys());
                    task.getValuePatterns().set(extension.getValuePatterns());
                    task.getReportFile().set(
                            project.getLayout().getBuildDirectory().file("reports/properties-validator/result.txt"));
                });
        project.getPluginManager().withPlugin("lifecycle-base",
                plugin -> project.getTasks().named("check", check -> check.dependsOn(validate)));
    }
}
