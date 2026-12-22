package dev.gradle.toolkit.cicd.releaseautomation;

import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;

/**
 * Configures releases.
 */
public abstract class ReleaseAutomationExtension {
    /**
     * A directory inside the repository.
     */
    public abstract DirectoryProperty getRepositoryDirectory();

    /**
     * The version to release.
     */
    public abstract Property<String> getVersion();

    /**
     * The text before the version in the tag.
     */
    public abstract Property<String> getTagPrefix();

    /**
     * A regular expression that the branch must match. Any branch is accepted without it.
     */
    public abstract Property<String> getReleaseBranchPattern();

    /**
     * Whether {@code createReleaseTag} may change the repository.
     */
    public abstract Property<Boolean> getAllowTagging();
}
