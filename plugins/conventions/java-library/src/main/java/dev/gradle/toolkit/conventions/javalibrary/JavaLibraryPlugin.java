package dev.gradle.toolkit.conventions.javalibrary;

import dev.gradle.toolkit.build.buildreproducibility.BuildReproducibilityPlugin;
import dev.gradle.toolkit.build.taskaliases.TaskAliasesPlugin;
import dev.gradle.toolkit.publishing.mavenpublishing.MavenPublishingPlugin;
import dev.gradle.toolkit.quality.codequality.CodeQualityPlugin;
import dev.gradle.toolkit.testing.testconventions.TestConventionsPlugin;
import dev.gradle.toolkit.testing.testcoverage.TestCoveragePlugin;
import org.gradle.api.Plugin;
import org.gradle.api.Project;

import java.util.List;

/**
 * The standard setup for a published Java library.
 */
public final class JavaLibraryPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        List.of(org.gradle.api.plugins.JavaLibraryPlugin.class, TestConventionsPlugin.class, TestCoveragePlugin.class,
                        CodeQualityPlugin.class, BuildReproducibilityPlugin.class, MavenPublishingPlugin.class,
                        TaskAliasesPlugin.class)
                .forEach(project.getPluginManager()::apply);
    }
}
