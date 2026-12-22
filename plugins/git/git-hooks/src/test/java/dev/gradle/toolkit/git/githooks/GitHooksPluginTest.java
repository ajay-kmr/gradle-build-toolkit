package dev.gradle.toolkit.git.githooks;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GitHooksPluginTest {
    @TempDir
    Path dir;

    private static final String HOOKS = "gitHooks { hooks = ['pre-commit': 'exit 1', 'pre-push': 'true']\n"
            + "overwriteExisting = providers.gradleProperty('force').present }";

    @Test
    void installsWorkingHookOnlyOnRequest() {
        TestBuild build = TestBuild.in(dir).apply("git-hooks", HOOKS).gitRepository("x");
        build.run("help");
        assertFalse(Files.exists(dir.resolve(".git/hooks/pre-commit")));
        build.runReusingCache("installGitHooks");
        assertThrows(IllegalStateException.class, () -> build.git("commit", "--allow-empty", "-m", "blocked"));
    }

    @Test
    void keepsForeignHook() {
        TestBuild build = TestBuild.in(dir).apply("git-hooks", HOOKS).gitRepository("x")
                .file(".git/hooks/pre-push", "mine");
        assertTrue(build.fail("installGitHooks").getOutput().contains(".git/hooks/pre-push already exists"));
        assertEquals("mine", build.read(".git/hooks/pre-push"));
        assertFalse(Files.exists(dir.resolve(".git/hooks/pre-commit")));
        build.run("installGitHooks", "-Pforce");
        assertTrue(build.read(".git/hooks/pre-push").startsWith("#!/bin/sh"));
    }
}
