package dev.gradle.toolkit.testing.testretry;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TestRetryPluginTest {
    @TempDir
    Path dir;

    @Test
    void retriesOnlyInCi() throws Exception {
        TestBuild build = TestBuild.in(dir).apply("core:java,test-retry",
                        "testing { suites { test { useJUnitJupiter('5.11.4') } } }")
                .file("src/test/java/demo/FlakyTest.java", """
                        package demo;
                        
                        import java.nio.file.*;
                        
                        class FlakyTest {
                            @org.junit.jupiter.api.Test
                            void failsFirst() throws Exception {
                                Path marker = Path.of("build/ran");
                                if (!Files.exists(marker)) {
                                    Files.createFile(marker);
                                    throw new IllegalStateException("first run");
                                }
                            }
                        }
                        """);
        build.fail("test");
        assertTrue(Files.deleteIfExists(dir.resolve("build/ran")));
        build.env("CI", "true").run("test");
        assertFalse(build.runReusingCache("test").getOutput().contains("first run"));
    }

    @Test
    void warnsWithoutItsPrerequisite() {
        String warning = "test-retry has no effect in root project 'consumer', "
                + "because it has no test tasks.";
        String output = TestBuild.in(dir).apply("test-retry", "").run("help").getOutput();
        assertTrue(output.contains(warning), output);
        output = TestBuild.in(dir).apply("test-retry", "afterEvaluate { apply plugin: 'java' }")
                .run("help").getOutput();
        assertFalse(output.contains("test-retry has no effect"), output);
    }
}
