package dev.gradle.toolkit.conventions.javaapplication;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.gradle.testkit.runner.BuildResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JavaApplicationPluginTest {
    @TempDir
    Path dir;

    @Test
    void buildsTestsChecksAndPackages() {
        TestBuild build = TestBuild.in(dir).apply("java-application", "application { mainClass = 'demo.Demo' }").javaSources();
        BuildResult result = build.runReusingCache("build");
        for (String task : new String[]{"test", "checkstyleMain", "pmdMain", "jacocoTestReport", "distZip"}) {
            assertNotNull(result.task(":" + task), task);
        }
        assertTrue(Files.exists(dir.resolve("build/distributions/consumer.zip")));
        assertTrue(build.run("run").getOutput().contains("demo 1"));
    }

    @Test
    void letsConsumerDefineAliases() {
        TestBuild build = TestBuild.in(dir).apply("java-application", "taskAliases { alias 'install', 'build' }").javaSources();
        assertNotNull(build.run("install").task(":build"));
        build.apply("java-application", "");
        assertFalse(build.run("tasks", "--all").getOutput().contains("Alias for"));
    }

    @Test
    void letsConsumerOverrideDefaults() {
        TestBuild build = TestBuild.in(dir).apply("java-application",
                "application { mainClass = 'demo.Demo' }\ntestCoverage { minimumLineCoverage = 0.99 }").javaSources();
        assertTrue(build.fail("check").getOutput().contains("lines covered ratio"));
    }
}
