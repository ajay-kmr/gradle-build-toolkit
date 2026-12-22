package dev.gradle.toolkit.publishing.containerpublishing;

import org.gradle.api.provider.Property;
import org.gradle.api.provider.SetProperty;

/**
 * Configures image publishing.
 */
public abstract class ContainerPublishingExtension {
    /**
     * The image name with its registry, without a tag.
     */
    public abstract Property<String> getImage();

    /**
     * The tags to push.
     */
    public abstract SetProperty<String> getTags();

    /**
     * The base image.
     */
    public abstract Property<String> getBaseImage();

    /**
     * The user, and optionally group, that the container runs as.
     */
    public abstract Property<String> getUser();

    /**
     * Whether images may be pushed.
     */
    public abstract Property<Boolean> getAllowPush();

    /**
     * The registry user name.
     */
    public abstract Property<String> getUsername();

    /**
     * The registry password.
     */
    public abstract Property<String> getPassword();
}
