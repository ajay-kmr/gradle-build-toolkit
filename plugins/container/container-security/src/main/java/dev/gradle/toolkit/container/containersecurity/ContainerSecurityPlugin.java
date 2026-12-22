package dev.gradle.toolkit.container.containersecurity;

import org.gradle.api.Plugin;
import org.gradle.api.Project;

/**
 * Scans a container image with Trivy.
 */
public final class ContainerSecurityPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        ContainerSecurityExtension extension =
                project.getExtensions().create("containerSecurity", ContainerSecurityExtension.class);
        extension.getExecutable().convention("trivy");
        extension.getFailOnSeverity().convention("HIGH");
        extension.getIgnoreUnfixed().convention(false);
        extension.getTimeoutSeconds().convention(900L);
        extension.getReportFile().convention(
                project.getLayout().getBuildDirectory().file("reports/container-security/trivy.json"));
        project.getTasks().register("scanContainer", ScanContainer.class, task -> {
            task.setGroup("verification");
            task.setDescription("Scans the container image for vulnerabilities with Trivy.");
            task.getExecutable().set(extension.getExecutable());
            task.getImage().set(extension.getImage());
            task.getFailOnSeverity().set(extension.getFailOnSeverity());
            task.getIgnoreUnfixed().set(extension.getIgnoreUnfixed());
            task.getTimeoutSeconds().set(extension.getTimeoutSeconds());
            task.getReportFile().set(extension.getReportFile());
        });
    }
}
