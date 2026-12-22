package dev.gradle.toolkit.dependency.dependencyupdates;

import org.gradle.api.provider.Property;

/**
 * Configures the search for updates.
 */
public abstract class DependencyUpdatesExtension {
    /**
     * Whether to report pre-releases as updates of releases.
     */
    public abstract Property<Boolean> getIncludePreReleases();
}
