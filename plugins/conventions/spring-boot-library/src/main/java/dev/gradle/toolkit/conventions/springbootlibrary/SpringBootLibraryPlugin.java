package dev.gradle.toolkit.conventions.springbootlibrary;

import dev.gradle.toolkit.conventions.javalibrary.JavaLibraryPlugin;
import dev.gradle.toolkit.pluginsupport.ContainerImages;
import dev.gradle.toolkit.testing.testconventions.TestConventionsExtension;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.springframework.boot.gradle.plugin.SpringBootPlugin;

import java.util.List;

/**
 * The standard setup for a library used by Spring Boot applications.
 */
public final class SpringBootLibraryPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        project.getPluginManager().apply(JavaLibraryPlugin.class);
        // No JUnit version of the toolkit: the Spring Boot versions below set it.
        project.getExtensions().getByType(TestConventionsExtension.class).getJunitVersion().convention("");
        ContainerImages.declareNone(project, "it is a Spring Boot library");
        // The Spring Boot plugin itself is not applied, since it would build an executable archive.
        for (String configuration : List.of("api", "annotationProcessor")) {
            project.getDependencies().add(configuration,
                    project.getDependencies().platform(SpringBootPlugin.BOM_COORDINATES));
        }
    }
}
