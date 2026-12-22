package dev.gradle.toolkit.conventions.springbootservicelibrary;

import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;

/**
 * Configures the service conventions. Each default comes from the Gradle property of the same name, if it is set.
 */
public abstract class SpringBootServiceExtension {
    /**
     * The Java version to compile, test and run with.
     */
    public abstract Property<Integer> getJavaVersion();

    /**
     * The largest heap of a test process, such as {@code 1g}.
     */
    public abstract Property<String> getTestHeap();

    /**
     * How many Spring application contexts the tests keep in memory.
     */
    public abstract Property<Integer> getTestContextCache();

    /**
     * Dependency versions to use whatever Spring Boot manages, each as {@code group:name:version}.
     */
    public abstract ListProperty<String> getForcedVersions();

    /**
     * Patterns of the class files that the {@code test} task runs.
     */
    public abstract ListProperty<String> getTestIncludes();

    /**
     * Whether Checkstyle, PMD and SpotBugs analyze only the main source set.
     */
    public abstract Property<Boolean> getAnalyzeMainOnly();
}
