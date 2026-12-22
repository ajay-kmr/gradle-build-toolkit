package dev.gradle.toolkit.gitutils;

import java.util.List;
import java.util.Optional;

/**
 * The state of a repository.
 *
 * @param branch   the current branch; empty for a detached HEAD
 * @param commit   the latest commit; empty in a repository without commits
 * @param headTags the tags on the latest commit, sorted
 * @param dirty    whether tracked files changed or untracked files exist
 * @param shallow  whether history is incomplete
 */
public record GitMetadata(Optional<String> branch, Optional<GitCommit> commit, List<String> headTags,
                          boolean dirty, boolean shallow) {
}
