package dev.gradle.toolkit.git.gitmetadata;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.gradle.testkit.runner.TaskOutcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GitMetadataPluginTest {
    @TempDir
    Path dir;

    @Test
    void writesMetadataAndTracksCommits() {
        TestBuild build = TestBuild.in(dir).apply("git-metadata", "").gitRepository("first").git("tag", "v1");
        assertEquals(TaskOutcome.UP_TO_DATE, build.runReusingCache("gitMetadata").task(":gitMetadata").getOutcome());
        String text = build.read("build/git/git.properties");
        assertTrue(text.contains("git.branch=main") && text.contains("git.tags=v1") && text.contains("git.dirty=false"), text);

        build.git("commit", "-q", "--allow-empty", "-m", "second");
        assertEquals(TaskOutcome.SUCCESS, build.run("gitMetadata").task(":gitMetadata").getOutcome());
        assertFalse(build.read("build/git/git.properties").equals(text));
    }

    @Test
    void reportsDetachedHeadWithoutBranch() {
        TestBuild build = TestBuild.in(dir).apply("git-metadata",
                "def b = gitMetadata.branch\ntasks.register('show') { doLast { println \"branch present: ${b.present}\" } }");
        build.gitRepository("first").git("checkout", "-q", "--detach");
        assertTrue(build.run("gitMetadata", "show").getOutput().contains("branch present: false"));
        String text = build.read("build/git/git.properties");
        assertTrue(text.contains("git.commit=") && text.contains("git.detached=true") && !text.contains("git.branch"), text);
    }

    @Test
    void readsRepositoryOnlyWhenNeeded() {
        TestBuild build = TestBuild.in(dir).apply("git-metadata", "");
        build.run("help");
        assertTrue(build.fail("gitMetadata").getOutput().contains("gitMetadata.repositoryDirectory"));
    }
}
