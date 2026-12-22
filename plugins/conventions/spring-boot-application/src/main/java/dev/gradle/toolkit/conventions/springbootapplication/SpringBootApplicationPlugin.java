package dev.gradle.toolkit.conventions.springbootapplication;

import dev.gradle.toolkit.conventions.javaapplication.JavaApplicationPlugin;
import dev.gradle.toolkit.testing.testconventions.TestConventionsExtension;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.springframework.boot.gradle.plugin.SpringBootPlugin;

import java.util.List;

/**
 * The standard setup for a Spring Boot application.
 */
public final class SpringBootApplicationPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        project.getPluginManager().apply(JavaApplicationPlugin.class);
        // No JUnit version of the toolkit: the Spring Boot versions below set it.
        project.getExtensions().getByType(TestConventionsExtension.class).getJunitVersion().convention("");
        project.getPluginManager().apply(SpringBootPlugin.class);
        // These configurations do not extend each other, so each needs the managed versions.
        for (String configuration : List.of("implementation", "annotationProcessor", "developmentOnly")) {
            project.getDependencies().add(configuration,
                    project.getDependencies().platform(SpringBootPlugin.BOM_COORDINATES));
        }
    }
}
