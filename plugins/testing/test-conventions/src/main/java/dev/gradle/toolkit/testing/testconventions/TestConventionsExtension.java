package dev.gradle.toolkit.testing.testconventions;

import org.gradle.api.provider.Property;

/**
 * Configures test conventions.
 */
public abstract class TestConventionsExtension {
    /**
     * The JUnit version for every test suite. With an empty value, JUnit is added without a version, and a
     * platform (BOM) of the project must set it. The Spring Boot conventions make this the default.
     */
    public abstract Property<String> getJunitVersion();

    /**
     * How many test processes may run at once for each test task. Test classes are spread over the processes.
     * The default is the Gradle property {@code testMaxParallelForks}, or else half of the processors.
     */
    public abstract Property<Integer> getMaxParallelForks();

    /**
     * What JUnit Jupiter runs at once on threads inside each test process: {@code none}, {@code classes} (the methods
     * of a class stay on one thread) or {@code all} (classes and methods). The default is the Gradle property
     * {@code testJunitParallel}, or else {@code none}.
     */
    public abstract Property<String> getJunitParallel();
}
