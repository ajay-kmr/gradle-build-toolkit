package dev.gradle.toolkit.dependency.dependencysecurity;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.provider.ProviderFactory;
import org.owasp.dependencycheck.gradle.DependencyCheckPlugin;
import org.owasp.dependencycheck.gradle.extension.DependencyCheckExtension;
import org.owasp.dependencycheck.gradle.tasks.ConfiguredTask;

import java.util.List;

/**
 * Scans dependencies for known vulnerabilities with OWASP Dependency-Check.
 */
public final class DependencySecurityPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        ProviderFactory providers = project.getProviders();
        DependencySecurityExtension extension =
                project.getExtensions().create("dependencySecurity", DependencySecurityExtension.class);
        extension.getFailOnCvss().convention(7.0f);
        extension.getAutoUpdate().convention(true);
        extension.getNvdApiKey().convention(
                providers.gradleProperty("nvdApiKey").orElse(providers.environmentVariable("NVD_API_KEY")));
        project.getPluginManager().apply(DependencyCheckPlugin.class);
        DependencyCheckExtension upstream = project.getExtensions().getByType(DependencyCheckExtension.class);
        upstream.getFailBuildOnCVSS().set(extension.getFailOnCvss());
        upstream.getAutoUpdate().set(extension.getAutoUpdate());
        upstream.getNvd().getApiKey().set(extension.getNvdApiKey());
        upstream.getFormats().set(List.of("HTML", "JSON"));
        project.getTasks().withType(ConfiguredTask.class).configureEach(task ->
                task.notCompatibleWithConfigurationCache("OWASP Dependency-Check uses the project while it runs"));
        project.getTasks().register("scanDependencies", task -> {
            task.setGroup("verification");
            task.setDescription("Scans dependencies for known vulnerabilities.");
            task.dependsOn("dependencyCheckAnalyze");
        });
    }
}
