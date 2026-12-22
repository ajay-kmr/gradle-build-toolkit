package dev.gradle.toolkit.project.projectreport;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.artifacts.Configuration;
import org.gradle.api.artifacts.Dependency;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Reports the structure of a project without resolving dependencies.
 */
public final class ProjectReportPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        ProjectReportExtension extension =
                project.getExtensions().create("projectReport", ProjectReportExtension.class);
        extension.getOutputFile().convention(project.getLayout().getBuildDirectory().file("reports/project/project.md"));
        // Providers are evaluated once the build is configured, so later additions are included.
        project.getTasks().register("projectReport", GenerateProjectReport.class, task -> {
            task.setGroup("help");
            task.setDescription("Writes a Markdown report of the project's structure.");
            task.getCoordinates().set(project.provider(
                    () -> project.getGroup() + ":" + project.getName() + ":" + project.getVersion()));
            task.getPluginClasses().set(project.provider(() -> project.getPlugins().stream()
                    .map(plugin -> plugin.getClass().getName().replace("_Decorated", "")).distinct().sorted().toList()));
            task.getModules().set(project.provider(
                    () -> project.getSubprojects().stream().map(Project::getPath).sorted().toList()));
            task.getDeclaredDependencies().set(project.provider(() -> declaredDependencies(project)));
            task.getOutputFile().set(extension.getOutputFile());
        });
    }

    private static Map<String, List<String>> declaredDependencies(Project project) {
        Map<String, List<String>> result = new TreeMap<>();
        for (Configuration configuration : project.getConfigurations()) {
            if (configuration.isCanBeDeclared() && !configuration.getDependencies().isEmpty()) {
                result.put(configuration.getName(), configuration.getDependencies().stream()
                        .map(ProjectReportPlugin::describe).distinct().sorted().toList());
            }
        }
        return result;
    }

    private static String describe(Dependency dependency) {
        String version = dependency.getVersion() == null ? "version managed elsewhere" : dependency.getVersion();
        return (dependency.getGroup() == null ? "" : dependency.getGroup() + ":") + dependency.getName()
                + " (" + version + ")";
    }
}
