package dev.gradle.toolkit.gitutils;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * An open repository. Close it after use.
 */
public interface GitRepository extends AutoCloseable {
    /**
     * Returns the state of the repository.
     */
    GitMetadata getMetadata() throws GitException;

    /**
     * Returns the current branch, or empty for a detached HEAD.
     */
    Optional<String> getCurrentBranch() throws GitException;

    /**
     * Returns the latest commit, or empty if there are none.
     */
    Optional<GitCommit> getLatestCommit() throws GitException;

    /**
     * Returns up to {@code limit} commits from HEAD, newest first.
     */
    List<GitCommit> getCommits(int limit) throws GitException;

    /**
     * Returns commits reachable from {@code to} but not from {@code from}, newest first.
     *
     * @param from a revision to exclude, or empty for the whole history
     * @throws GitException if a revision does not exist
     */
    List<GitCommit> getCommitsBetween(Optional<String> from, String to) throws GitException;

    /**
     * Returns all tags, sorted by name.
     */
    List<GitTag> getTags() throws GitException;

    /**
     * Returns the nearest tag reachable from HEAD whose name starts with a prefix, or empty if there is none.
     */
    Optional<TagDistance> getNearestTag(String prefix) throws GitException;

    /**
     * Returns whether tracked files changed or untracked files exist.
     */
    boolean hasUncommittedChanges() throws GitException;

    /**
     * Returns the URL of a remote without any credentials, or empty if it is not configured.
     */
    Optional<String> getRemoteUrl(String remote) throws GitException;

    /**
     * Returns the hooks directory, which linked worktrees share and {@code core.hooksPath} can change.
     */
    Path getHooksDirectory() throws GitException;

    /**
     * Creates an annotated tag on HEAD. It is not pushed.
     *
     * @throws GitException if the tag exists or there are no commits
     */
    void createTag(String name, String message) throws GitException;

    @Override
    void close();
}
