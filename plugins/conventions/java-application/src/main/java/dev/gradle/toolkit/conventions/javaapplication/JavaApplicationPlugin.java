package dev.gradle.toolkit.conventions.javaapplication;

import dev.gradle.toolkit.build.buildreproducibility.BuildReproducibilityPlugin;
import dev.gradle.toolkit.build.taskaliases.TaskAliasesPlugin;
import dev.gradle.toolkit.pluginsupport.LocalConfiguration;
import dev.gradle.toolkit.quality.codequality.CodeQualityPlugin;
import dev.gradle.toolkit.testing.testconventions.TestConventionsPlugin;
import dev.gradle.toolkit.testing.testcoverage.TestCoveragePlugin;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.plugins.ApplicationPlugin;

import java.util.List;

/**
 * The standard setup for a Java application.
 */
public final class JavaApplicationPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        List.of(ApplicationPlugin.class, TestConventionsPlugin.class, TestCoveragePlugin.class, CodeQualityPlugin.class,
                BuildReproducibilityPlugin.class, TaskAliasesPlugin.class).forEach(project.getPluginManager()::apply);
        LocalConfiguration.excludeFromArchives(project);
    }
}
