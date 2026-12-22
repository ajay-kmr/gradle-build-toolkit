package dev.gradle.toolkit.cicd.releaseautomation;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReleaseAutomationPluginTest {
    @TempDir
    Path dir;

    private TestBuild build() {
        return TestBuild.in(dir).apply("release-automation", """
                        version = providers.gradleProperty('v').getOrElse('1.2.0')
                        releaseAutomation {
                            releaseBranchPattern = 'main'
                            allowTagging = providers.gradleProperty('tag').present
                        }
                        """).gitRepository("one").git("config", "user.name", "T").git("config", "user.email", "t@example.com")
                .git("config", "tag.gpgsign", "false");
    }

    private boolean tagged() {
        return Files.exists(dir.resolve(".git/refs/tags/v1.2.0"));
    }

    @Test
    void tagsOnlyWhenEnabled() {
        TestBuild build = build();
        build.runReusingCache("releaseCheck");
        assertTrue(build.fail("createReleaseTag").getOutput().contains("releaseAutomation.allowTagging"));
        assertFalse(tagged());
        build.run("createReleaseTag", "-Ptag");
        assertTrue(tagged());
        assertTrue(build.fail("releaseCheck").getOutput().contains("'v1.2.0' already exists"));
    }

    @Test
    void refusesDirtyTreeSnapshotAndBranch() {
        TestBuild build = build().file("new.txt", "").git("checkout", "-q", "-b", "other");
        String output = build.fail("createReleaseTag", "-Ptag").getOutput();
        assertTrue(output.contains("uncommitted changes") && output.contains("'other' does not match 'main'"), output);
        assertFalse(tagged());
        assertTrue(build.fail("releaseCheck", "-Pv=1.2.0-SNAPSHOT").getOutput().contains("not a semantic release version"));
    }
}
