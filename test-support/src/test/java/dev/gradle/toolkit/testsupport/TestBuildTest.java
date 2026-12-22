package dev.gradle.toolkit.testsupport;

import org.gradle.testkit.runner.UnexpectedBuildFailure;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TestBuildTest {
    @TempDir
    Path directory;

    @Test
    void acceptsTaskThatReusesConfigurationCache() {
        TestBuild build = TestBuild.in(directory).file("build.gradle", "tasks.register('ok') { doLast { println 'done' } }");
        assertTrue(build.runReusingCache("ok").getOutput().contains("done"));
    }

    @Test
    void runsOnTheJavaOfTheTest() {
        TestBuild build = TestBuild.in(directory).file("build.gradle", "println \"java: ${JavaVersion.current().majorVersion}\"");
        assertTrue(build.run("help").getOutput().contains("java: " + Runtime.version().feature()));
    }

    @Test
    void rejectsTaskThatUsesProjectAtExecution() {
        TestBuild build = TestBuild.in(directory)
                .file("build.gradle", "tasks.register('bad') { doLast { println it.project.name } }");
        assertThrows(UnexpectedBuildFailure.class, () -> build.runReusingCache("bad"));
    }
}
