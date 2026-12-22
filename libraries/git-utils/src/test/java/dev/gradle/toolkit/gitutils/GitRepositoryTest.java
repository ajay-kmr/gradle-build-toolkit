package dev.gradle.toolkit.gitutils;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GitRepositoryTest {
    @TempDir
    Path dir;
    Path repo;

    @BeforeEach
    void createRepository() throws Exception {
        repo = Files.createDirectory(dir.resolve("repo"));
        git(repo, "init", "-q", "-b", "main");
    }

    static void git(Path directory, String... arguments) throws Exception {
        List<String> command = new java.util.ArrayList<>(List.of("git", "-c", "user.name=T", "-c", "user.email=t@example.com",
                "-c", "commit.gpgsign=false", "-c", "tag.gpgsign=false", "-c", "protocol.file.allow=always"));
        command.addAll(List.of(arguments));
        ProcessBuilder builder = new ProcessBuilder(command).directory(directory.toFile()).redirectErrorStream(true);
        builder.environment().put("GIT_CONFIG_GLOBAL", "/dev/null");
        builder.environment().put("GIT_CONFIG_SYSTEM", "/dev/null");
        Process process = builder.start();
        String output = new String(process.getInputStream().readAllBytes());
        assertEquals(0, process.waitFor(), output);
    }

    void commit(String message) throws Exception {
        git(repo, "commit", "-q", "--allow-empty", "-m", message);
    }

    GitRepository open(Path path) throws GitException {
        return GitProvider.create().openRepository(path);
    }

    @Test
    void readsMetadata() throws Exception {
        commit("first\n\nbody");
        git(repo, "tag", "v1");
        git(repo, "tag", "-a", "v1-annotated", "-m", "x");
        try (GitRepository git = open(repo)) {
            GitMetadata metadata = git.getMetadata();
            assertEquals(Optional.of("main"), metadata.branch());
            assertEquals("first", metadata.commit().orElseThrow().subject());
            assertEquals("T", metadata.commit().orElseThrow().author());
            assertEquals(List.of("v1", "v1-annotated"), metadata.headTags());
            assertFalse(metadata.dirty() || metadata.shallow());
            Files.writeString(repo.resolve("new"), "");
            assertTrue(git.hasUncommittedChanges());
        }
    }

    @Test
    void distinguishesMissingFromInaccessible() throws Exception {
        assertThrows(NotARepositoryException.class, () -> open(Files.createDirectory(dir.resolve("plain"))));
        Files.writeString(repo.resolve(".git/config"), "[broken");
        GitException e = assertThrows(GitException.class, () -> open(repo));
        assertFalse(e instanceof NotARepositoryException);
    }

    @Test
    void handlesRepositoryWithoutCommits() throws Exception {
        try (GitRepository git = open(repo)) {
            assertEquals(Optional.empty(), git.getMetadata().commit());
            assertEquals(Optional.empty(), git.getNearestTag(""));
            assertEquals(List.of(), git.getTags());
        }
    }

    @Test
    void reportsDetachedHeadAsAbsentBranch() throws Exception {
        commit("one");
        git(repo, "checkout", "-q", "--detach");
        try (GitRepository git = open(repo)) {
            assertEquals(Optional.empty(), git.getCurrentBranch());
        }
    }

    @Test
    void detectsShallowClone() throws Exception {
        commit("one");
        commit("two");
        git(dir, "clone", "-q", "--depth", "1", repo.toUri().toString(), "shallow");
        try (GitRepository git = open(dir.resolve("shallow"))) {
            assertTrue(git.getMetadata().shallow());
            assertEquals(1, git.getCommits(10).size());
        }
    }

    @Test
    void opensSubdirectoryAndLinkedWorktree() throws Exception {
        commit("one");
        git(repo, "worktree", "add", "-q", "-b", "other", dir.resolve("tree").toString());
        try (GitRepository git = open(dir.resolve("tree"))) {
            assertEquals(Optional.of("other"), git.getCurrentBranch());
            assertEquals("one", git.getLatestCommit().orElseThrow().subject());
            assertFalse(git.hasUncommittedChanges());
            assertEquals(repo.resolve(".git/hooks").toRealPath(), git.getHooksDirectory().toRealPath());
        }
        try (GitRepository git = open(Files.createDirectories(repo.resolve("a/b")))) {
            assertEquals(Optional.of("main"), git.getCurrentBranch());
        }
    }

    @Test
    void findsNearestTagAndRange() throws Exception {
        commit("one");
        git(repo, "tag", "v1.0.0-rc.1");
        git(repo, "tag", "v1.0.0");
        git(repo, "tag", "other");
        commit("two");
        commit("three");
        try (GitRepository git = open(repo)) {
            assertEquals(Optional.of(new TagDistance("v1.0.0", 2)), git.getNearestTag("v"));
            assertEquals(Optional.empty(), git.getNearestTag("release-"));
            assertEquals(List.of("three", "two"), git.getCommitsBetween(Optional.of("v1.0.0"), "HEAD").stream()
                    .map(GitCommit::subject).toList());
            assertEquals(3, git.getCommitsBetween(Optional.empty(), "HEAD").size());
            assertThrows(GitException.class, () -> git.getCommitsBetween(Optional.of("nope"), "HEAD"));
        }
    }

    @Test
    void removesCredentialsFromRemoteUrl() throws Exception {
        git(repo, "remote", "add", "origin", "https://user:s3cret@example.com/a.git");
        git(repo, "remote", "add", "token", "https://t0ken@example.com/a.git");
        git(repo, "remote", "add", "ssh", "git@example.com:a/b.git");
        try (GitRepository git = open(repo)) {
            assertEquals(Optional.of("https://example.com/a.git"), git.getRemoteUrl("origin"));
            assertEquals(Optional.of("https://example.com/a.git"), git.getRemoteUrl("token"));
            assertEquals(Optional.of("git@example.com:a/b.git"), git.getRemoteUrl("ssh"));
            assertEquals(Optional.empty(), git.getRemoteUrl("none"));
        }
    }

    @Test
    void createsTagOnce() throws Exception {
        commit("one");
        git(repo, "config", "user.name", "T");
        git(repo, "config", "user.email", "t@example.com");
        git(repo, "config", "tag.gpgsign", "false");
        try (GitRepository git = open(repo)) {
            git.createTag("v1", "Release");
            assertEquals("v1", git.getTags().get(0).name());
            assertThrows(GitException.class, () -> git.createTag("v1", "Again"));
        }
    }

    @Test
    void usesConfiguredHooksPath() throws Exception {
        git(repo, "config", "core.hooksPath", ".githooks");
        try (GitRepository git = open(repo)) {
            assertEquals(repo.toRealPath().resolve(".githooks"), git.getHooksDirectory());
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }
}
