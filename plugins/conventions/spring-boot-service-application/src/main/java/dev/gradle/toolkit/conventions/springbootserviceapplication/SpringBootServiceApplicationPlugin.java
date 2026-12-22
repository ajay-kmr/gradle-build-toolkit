package dev.gradle.toolkit.conventions.springbootserviceapplication;

import dev.gradle.toolkit.conventions.springbootapplication.SpringBootApplicationPlugin;
import dev.gradle.toolkit.conventions.springbootservicelibrary.ServiceConventions;
import org.gradle.api.Plugin;
import org.gradle.api.Project;

/**
 * The standard setup for the application of a Spring Boot service.
 */
public final class SpringBootServiceApplicationPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        project.getPluginManager().apply(SpringBootApplicationPlugin.class);
        ServiceConventions.apply(project);
    }
}
