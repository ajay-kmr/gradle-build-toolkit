package dev.gradle.toolkit.publishing.artifactpublishing;

import org.gradle.api.NamedDomainObjectContainer;

/**
 * Configures extra files to publish.
 */
public abstract class ArtifactPublishingExtension {
    /**
     * The files by name.
     */
    public abstract NamedDomainObjectContainer<PublishedFile> getFiles();
}
