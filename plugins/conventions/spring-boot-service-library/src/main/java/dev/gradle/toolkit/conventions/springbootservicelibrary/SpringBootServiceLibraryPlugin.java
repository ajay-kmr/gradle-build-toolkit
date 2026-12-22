package dev.gradle.toolkit.conventions.springbootservicelibrary;

import dev.gradle.toolkit.conventions.springbootlibrary.SpringBootLibraryPlugin;
import org.gradle.api.Plugin;
import org.gradle.api.Project;

/**
 * The standard setup for a library of a Spring Boot service.
 */
public final class SpringBootServiceLibraryPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        project.getPluginManager().apply(SpringBootLibraryPlugin.class);
        ServiceConventions.apply(project);
    }
}
