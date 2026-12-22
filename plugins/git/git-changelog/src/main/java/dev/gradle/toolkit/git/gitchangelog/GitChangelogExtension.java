package dev.gradle.toolkit.git.gitchangelog;

import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;

/**
 * Configures the changelog.
 */
public abstract class GitChangelogExtension {
    /**
     * A directory inside the repository.
     */
    public abstract DirectoryProperty getRepositoryDirectory();

    /**
     * The revision to start after. By default, the nearest tag with the prefix, or the first commit.
     */
    public abstract Property<String> getFrom();

    /**
     * The last revision to include.
     */
    public abstract Property<String> getTo();

    /**
     * The prefix of tags that mark releases.
     */
    public abstract Property<String> getTagPrefix();

    /**
     * The heading.
     */
    public abstract Property<String> getTitle();

    /**
     * The file to write.
     */
    public abstract RegularFileProperty getOutputFile();
}
