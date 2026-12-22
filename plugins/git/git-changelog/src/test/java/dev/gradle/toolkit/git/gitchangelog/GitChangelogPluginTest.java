package dev.gradle.toolkit.git.gitchangelog;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class GitChangelogPluginTest {
    @TempDir
    Path dir;

    @Test
    void coversCommitsSinceLastTagOrConfiguredRange() {
        TestBuild build = TestBuild.in(dir).apply("git-changelog",
                "if (providers.gradleProperty('all').present) { gitChangelog { from = 'base' } }");
        build.gitRepository("feat: zero").git("tag", "base").git("commit", "-q", "--allow-empty", "-m", "feat: one")
                .git("tag", "v1").git("commit", "-q", "--allow-empty", "-m", "Unconventional");
        build.runReusingCache("generateChangelog");
        String text = build.read("build/changelog/CHANGELOG.md");
        assertTrue(text.contains("## Other\n\n- Unconventional") && !text.contains("one"), text);
        build.run("generateChangelog", "-Pall");
        text = build.read("build/changelog/CHANGELOG.md");
        assertTrue(text.contains("- one") && text.contains("- Unconventional") && !text.contains("zero"), text);
    }

    @Test
    void namesUnknownRevision() {
        TestBuild build = TestBuild.in(dir).apply("git-changelog", "gitChangelog { from = 'nope' }").gitRepository("x");
        assertTrue(build.fail("generateChangelog").getOutput().contains("Unknown revision 'nope'"));
    }
}
