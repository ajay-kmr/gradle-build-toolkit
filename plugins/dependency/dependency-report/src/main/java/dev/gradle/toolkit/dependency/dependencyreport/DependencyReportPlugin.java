package dev.gradle.toolkit.dependency.dependencyreport;

import org.gradle.api.Plugin;
import org.gradle.api.Project;

import java.util.List;

/**
 * Reports resolved dependencies in a stable format.
 */
public final class DependencyReportPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        DependencyReportExtension extension =
                project.getExtensions().create("dependencyReport", DependencyReportExtension.class);
        extension.getConfigurations().convention(List.of("compileClasspath", "runtimeClasspath"));
        extension.getOutputFile().convention(
                project.getLayout().getBuildDirectory().file("reports/dependencies/dependencies.json"));
        project.getTasks().register("dependencyReportJson", GenerateDependencyReport.class, task -> {
            task.setGroup("help");
            task.setDescription("Writes the resolved dependencies of the configured classpaths to a JSON file.");
            for (String name : extension.getConfigurations().get()) {
                task.getRoots().put(name, project.getConfigurations().named(name)
                        .flatMap(c -> c.getIncoming().getResolutionResult().getRootComponent()));
            }
            task.getOutputFile().set(extension.getOutputFile());
        });
    }
}
