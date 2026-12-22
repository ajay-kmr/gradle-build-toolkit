package dev.gradle.toolkit.git.gitversioning;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class GitVersioningPluginTest {
    @TempDir
    Path dir;

    @Test
    void derivesPreReleaseAfterTag() {
        TestBuild build = TestBuild.in(dir).apply("git-versioning", "version = '9'\nprintln \"project: $version\"");
        build.gitRepository("one").git("tag", "v1.2.0");
        for (int i = 0; i < 3; i++) {
            build.git("commit", "-q", "--allow-empty", "-m", "c" + i);
        }
        String output = build.runReusingCache("printGitVersion").getOutput();
        assertTrue(output.contains("1.2.1-dev.3+"), output);
        assertTrue(build.run("properties", "--property", "version").getOutput().contains("version: 9"));
    }

    @Test
    void setsProjectVersionOnlyWhenAsked() {
        TestBuild build = TestBuild.in(dir).apply("git-versioning", "gitVersioning { applyToProject = true }");
        build.gitRepository("one").git("tag", "v2.0.0");
        assertTrue(build.run("properties", "--property", "version").getOutput().contains("version: 2.0.0"));
        build.git("commit", "-q", "--allow-empty", "-m", "next");
        assertTrue(build.run("properties", "--property", "version").getOutput().contains("version: 2.0.1-dev.1+"));
    }

    @Test
    void explainsMalformedTag() {
        TestBuild build = TestBuild.in(dir).apply("git-versioning", "").gitRepository("one").git("tag", "vendor");
        assertTrue(build.fail("printGitVersion").getOutput().contains("gitVersioning.tagPrefix"));
    }
}
