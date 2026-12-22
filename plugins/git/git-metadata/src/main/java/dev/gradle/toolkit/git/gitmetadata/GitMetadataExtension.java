package dev.gradle.toolkit.git.gitmetadata;

import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Provider;
import org.gradle.api.provider.ProviderFactory;

import javax.inject.Inject;
import java.util.Map;

/**
 * Configures Git metadata. Reading any value inspects the repository; declaring it does not.
 */
public abstract class GitMetadataExtension {
    private final Provider<Map<String, String>> metadata;

    /**
     * Called by Gradle.
     */
    @Inject
    public GitMetadataExtension(ProviderFactory providers) {
        metadata = providers.of(GitMetadataSource.class,
                spec -> spec.getParameters().getRepositoryDirectory().set(getRepositoryDirectory()));
    }

    /**
     * A directory inside the repository.
     */
    public abstract DirectoryProperty getRepositoryDirectory();

    /**
     * Where the {@code gitMetadata} task writes.
     */
    public abstract RegularFileProperty getOutputFile();

    /**
     * Returns all metadata under the keys written to the file.
     */
    public Provider<Map<String, String>> getMetadata() {
        return metadata;
    }

    /**
     * Returns the branch; absent for a detached HEAD.
     */
    public Provider<String> getBranch() {
        return metadata.map(values -> values.get("git.branch"));
    }

    /**
     * Returns the full commit hash; absent without commits.
     */
    public Provider<String> getCommit() {
        return metadata.map(values -> values.get("git.commit"));
    }

    /**
     * Returns the short commit hash; absent without commits.
     */
    public Provider<String> getShortCommit() {
        return metadata.map(values -> values.get("git.commit.short"));
    }

    /**
     * Returns whether there are uncommitted changes.
     */
    public Provider<Boolean> getDirty() {
        return metadata.map(values -> Boolean.valueOf(values.get("git.dirty")));
    }
}
