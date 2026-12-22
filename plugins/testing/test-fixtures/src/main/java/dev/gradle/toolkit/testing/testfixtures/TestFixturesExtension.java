package dev.gradle.toolkit.testing.testfixtures;

import org.gradle.api.provider.Property;

/**
 * Configures test fixtures.
 */
public abstract class TestFixturesExtension {
    /**
     * Whether to publish the fixtures with the project.
     */
    public abstract Property<Boolean> getPublish();
}
