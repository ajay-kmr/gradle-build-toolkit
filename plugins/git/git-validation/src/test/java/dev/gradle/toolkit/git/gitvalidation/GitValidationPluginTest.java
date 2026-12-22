package dev.gradle.toolkit.git.gitvalidation;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class GitValidationPluginTest {
    @TempDir
    Path dir;

    private static final String RULES = """
            gitValidation {
                branchPattern = 'main|feature/.+'
                commitMessagePattern = '(feat|fix): .+'
                requireCleanWorkingTree = true
                if (providers.gradleProperty('ciBranch').present) { branch = providers.gradleProperty('ciBranch') }
            }
            """;

    @Test
    void acceptsValidRepository() {
        TestBuild.in(dir).apply("git-validation", RULES).gitRepository("feat: x").runReusingCache("validateGit");
    }

    @Test
    void reportsEveryViolation() {
        TestBuild build = TestBuild.in(dir).apply("git-validation", RULES).gitRepository("stuff")
                .git("checkout", "-q", "-b", "my-branch").file("new.txt", "");
        String output = build.fail("validateGit").getOutput();
        assertTrue(output.contains("'my-branch' does not match 'main|feature/.+'"), output);
        assertTrue(output.contains("gitValidation.branchPattern") && output.contains("'stuff'")
                && output.contains("uncommitted changes"), output);
    }

    @Test
    void needsBranchNameForDetachedHead() {
        TestBuild build = TestBuild.in(dir).apply("git-validation", RULES).gitRepository("fix: x")
                .git("checkout", "-q", "--detach");
        assertTrue(build.fail("validateGit").getOutput().contains("HEAD is detached"));
        build.run("validateGit", "-PciBranch=feature/a");
    }

    @Test
    void needsAtLeastOneRule() {
        TestBuild build = TestBuild.in(dir).apply("git-validation", "").gitRepository("x");
        assertTrue(build.fail("validateGit").getOutput().contains("No Git rules are configured"));
        for (String rule : new String[]{"branchPattern = 'main'", "commitMessagePattern = 'x'",
                "requireCleanWorkingTree = true"}) {
            build.apply("git-validation", "gitValidation { " + rule + " }").gitRepository("x").run("validateGit");
        }
    }
}
