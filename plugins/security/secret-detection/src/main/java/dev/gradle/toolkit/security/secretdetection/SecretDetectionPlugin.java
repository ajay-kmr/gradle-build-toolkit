package dev.gradle.toolkit.security.secretdetection;

import org.gradle.api.Plugin;
import org.gradle.api.Project;

/**
 * Scans for secrets with Gitleaks.
 */
public final class SecretDetectionPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        SecretDetectionExtension extension =
                project.getExtensions().create("secretDetection", SecretDetectionExtension.class);
        extension.getExecutable().convention("gitleaks");
        extension.getSourceDirectory().convention(project.getLayout().getProjectDirectory());
        extension.getScanHistory().convention(false);
        extension.getTimeoutSeconds().convention(600L);
        extension.getReportFile().convention(
                project.getLayout().getBuildDirectory().file("reports/secret-detection/gitleaks.json"));
        project.getTasks().register("detectSecrets", DetectSecrets.class, task -> {
            task.setGroup("verification");
            task.setDescription("Scans for secrets with Gitleaks.");
            task.getExecutable().set(extension.getExecutable());
            task.getSourceDirectory().set(extension.getSourceDirectory());
            task.getScanHistory().set(extension.getScanHistory());
            task.getConfigFile().set(extension.getConfigFile());
            task.getTimeoutSeconds().set(extension.getTimeoutSeconds());
            task.getReportFile().set(extension.getReportFile());
        });
    }
}
