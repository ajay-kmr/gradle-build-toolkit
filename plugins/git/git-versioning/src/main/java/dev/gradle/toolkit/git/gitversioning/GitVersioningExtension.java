package dev.gradle.toolkit.git.gitversioning;

import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.provider.Provider;
import org.gradle.api.provider.ProviderFactory;

import javax.inject.Inject;

/**
 * Configures how a version is derived from Git.
 */
public abstract class GitVersioningExtension {
    private final Provider<String> version;

    /**
     * Called by Gradle.
     */
    @Inject
    public GitVersioningExtension(ProviderFactory providers) {
        version = providers.of(DerivedVersionSource.class, spec -> {
            spec.getParameters().getRepositoryDirectory().set(getRepositoryDirectory());
            spec.getParameters().getTagPrefix().set(getTagPrefix());
            spec.getParameters().getInitialVersion().set(getInitialVersion());
        });
    }

    /**
     * A directory inside the repository.
     */
    public abstract DirectoryProperty getRepositoryDirectory();

    /**
     * The text before the version in a version tag. Other tags are ignored.
     */
    public abstract Property<String> getTagPrefix();

    /**
     * The version to count towards before the first version tag.
     */
    public abstract Property<String> getInitialVersion();

    /**
     * Whether to set {@code project.version}. This reads the repository while configuring.
     */
    public abstract Property<Boolean> getApplyToProject();

    /**
     * Returns the derived version.
     */
    public Provider<String> getVersion() {
        return version;
    }
}
