package dev.gradle.toolkit.build.buildcompatibility;

import org.gradle.api.provider.Property;

/**
 * Configures supported versions. Limits are inclusive, and none is set by default.
 */
public abstract class BuildCompatibilityExtension {
    /**
     * The lowest supported Gradle version.
     */
    public abstract Property<String> getMinimumGradle();

    /**
     * The highest supported Gradle version.
     */
    public abstract Property<String> getMaximumGradle();

    /**
     * The lowest supported major Java version for running Gradle.
     */
    public abstract Property<Integer> getMinimumJava();

    /**
     * The highest supported major Java version for running Gradle.
     */
    public abstract Property<Integer> getMaximumJava();
}
