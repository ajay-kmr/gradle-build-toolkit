package dev.gradle.toolkit.publishing.mavenpublishing;

import org.gradle.api.NamedDomainObjectContainer;
import org.gradle.api.provider.Property;

/**
 * Configures Maven publishing.
 */
public abstract class MavenPublishingExtension {
    /**
     * The URL of the repository. Without it, only local publishing is possible.
     */
    public abstract Property<String> getRepositoryUrl();

    /**
     * The URL of the repository for snapshot versions, if it is a different one.
     */
    public abstract Property<String> getSnapshotRepositoryUrl();

    /**
     * Whether to publish a Javadoc JAR.
     */
    public abstract Property<Boolean> getIncludeJavadoc();

    /**
     * The home page of the project.
     */
    public abstract Property<String> getProjectUrl();

    /**
     * The name of the license, such as {@code Apache-2.0}.
     */
    public abstract Property<String> getLicenseName();

    /**
     * The address of the license text.
     */
    public abstract Property<String> getLicenseUrl();

    /**
     * The address of the Git repository, as used in a browser.
     */
    public abstract Property<String> getScmUrl();

    /**
     * The developers by ID.
     */
    public abstract NamedDomainObjectContainer<PomDeveloper> getDevelopers();
}
