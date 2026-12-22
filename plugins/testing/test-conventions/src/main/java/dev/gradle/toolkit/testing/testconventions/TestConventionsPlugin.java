package dev.gradle.toolkit.testing.testconventions;

import dev.gradle.toolkit.pluginsupport.Prerequisites;
import org.gradle.api.InvalidUserDataException;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.plugins.jvm.JvmTestSuite;
import org.gradle.api.provider.ProviderFactory;
import org.gradle.api.tasks.testing.Test;
import org.gradle.api.tasks.testing.logging.TestExceptionFormat;
import org.gradle.api.tasks.testing.logging.TestLogEvent;
import org.gradle.testing.base.TestingExtension;

import java.util.Map;

/**
 * Runs Java tests on JUnit Platform in parallel with consistent logging.
 */
public final class TestConventionsPlugin implements Plugin<Project> {
    /**
     * The default JUnit version.
     */
    static final String JUNIT_VERSION = "5.11.4";

    @Override
    public void apply(Project project) {
        Prerequisites.warnWithoutJava(project, "test-conventions");
        TestConventionsExtension extension =
                project.getExtensions().create("testConventions", TestConventionsExtension.class);
        extension.getJunitVersion().convention(JUNIT_VERSION);
        ProviderFactory providers = project.getProviders();
        extension.getMaxParallelForks().convention(providers.gradleProperty("testMaxParallelForks")
                .map(Integer::valueOf).orElse(Math.max(1, Runtime.getRuntime().availableProcessors() / 2)));
        extension.getJunitParallel().convention(providers.gradleProperty("testJunitParallel").orElse("none"));
        project.getPluginManager().withPlugin("java", plugin -> {
            project.getExtensions().getByType(TestingExtension.class).getSuites().withType(JvmTestSuite.class)
                    // With an empty version the dependency has none, so that a platform of the project sets it.
                    .configureEach(suite -> suite.useJUnitJupiter(extension.getJunitVersion()));
            project.getTasks().withType(Test.class).configureEach(test -> {
                test.setMaxParallelForks(extension.getMaxParallelForks().get());
                junitParallel(extension.getJunitParallel().get()).forEach(test::systemProperty);
                test.getTestLogging().events(TestLogEvent.FAILED, TestLogEvent.SKIPPED);
                test.getTestLogging().setExceptionFormat(TestExceptionFormat.FULL);
            });
        });
    }

    /**
     * Returns the JUnit Platform settings for a value of {@code junitParallel}. For {@code none} there are none, so
     * that a {@code junit-platform.properties} file of the project still decides.
     */
    static Map<String, String> junitParallel(String value) {
        return switch (value) {
            case "none" -> Map.of();
            case "classes" -> settings("same_thread");
            case "all" -> settings("concurrent");
            default -> throw new InvalidUserDataException(
                    "testConventions.junitParallel must be 'none', 'classes' or 'all', but is '" + value + "'.");
        };
    }

    private static Map<String, String> settings(String methods) {
        return Map.of(
                "junit.jupiter.execution.parallel.enabled", "true",
                "junit.jupiter.execution.parallel.mode.default", methods,
                "junit.jupiter.execution.parallel.mode.classes.default", "concurrent");
    }
}
