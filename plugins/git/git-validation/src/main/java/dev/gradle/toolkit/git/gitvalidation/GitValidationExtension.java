package dev.gradle.toolkit.git.gitvalidation;

import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;

/**
 * Configures Git rules. A rule without a pattern is not checked.
 */
public abstract class GitValidationExtension {
    /**
     * A directory inside the repository.
     */
    public abstract DirectoryProperty getRepositoryDirectory();

    /**
     * The branch name to check instead of the checked-out one, for CI systems that detach HEAD.
     */
    public abstract Property<String> getBranch();

    /**
     * A regular expression that the whole branch name must match.
     */
    public abstract Property<String> getBranchPattern();

    /**
     * A regular expression that the whole first line of the latest commit message must match.
     */
    public abstract Property<String> getCommitMessagePattern();

    /**
     * Whether uncommitted changes are an error.
     */
    public abstract Property<Boolean> getRequireCleanWorkingTree();
}
