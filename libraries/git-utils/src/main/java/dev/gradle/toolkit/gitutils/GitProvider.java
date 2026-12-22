package dev.gradle.toolkit.gitutils;

import java.nio.file.Path;

/**
 * Opens repositories.
 */
public interface GitProvider {
    /**
     * Opens the repository that contains a path, including a subdirectory or linked worktree.
     *
     * @throws NotARepositoryException if no repository contains the path
     * @throws GitException            if the repository cannot be read
     */
    GitRepository openRepository(Path path) throws GitException;

    /**
     * Returns the default provider.
     */
    static GitProvider create() {
        return new dev.gradle.toolkit.gitutils.internal.jgit.JGitProvider();
    }
}
