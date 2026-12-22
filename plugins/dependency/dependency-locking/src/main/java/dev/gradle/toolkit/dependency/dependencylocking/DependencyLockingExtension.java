package dev.gradle.toolkit.dependency.dependencylocking;

import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;

/**
 * Configures dependency locking.
 */
public abstract class DependencyLockingExtension {
    /**
     * How to treat the lock file: default, strict or lenient.
     */
    public abstract Property<String> getLockMode();

    /**
     * The names of the configurations to lock.
     */
    public abstract ListProperty<String> getConfigurations();
}
