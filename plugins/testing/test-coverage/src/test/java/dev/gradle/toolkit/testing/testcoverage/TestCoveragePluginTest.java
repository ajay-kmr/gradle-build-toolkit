package dev.gradle.toolkit.testing.testcoverage;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TestCoveragePluginTest {
    @TempDir
    Path dir;

    @Test
    void reportsAndEnforcesOnlyWhenConfigured() {
        TestBuild build = TestBuild.in(dir).apply("test-coverage,core:java", """
                testing { suites { test { useJUnitJupiter('5.11.4') } } }
                if (providers.gradleProperty('min').present) { testCoverage { minimumLineCoverage = 0.99 } }
                """).javaSources();
        build.runReusingCache("check");
        assertTrue(Files.exists(dir.resolve("build/reports/jacoco/test/jacocoTestReport.xml")));
        assertTrue(Files.exists(dir.resolve("build/reports/jacoco/test/html/index.html")));
        String output = build.fail("check", "-Pmin").getOutput();
        assertTrue(output.contains("lines covered ratio is"), output);
    }

    @Test
    void countsCodeWithoutTestsAsUncovered() {
        TestBuild build = TestBuild.in(dir).apply("test-coverage,core:java", "testCoverage { minimumLineCoverage = 0.5 }")
                .file("src/main/java/demo/Shape.java", "package demo; interface Shape { int area(); }");
        build.runReusingCache("check");
        build.file("src/main/java/demo/Code.java", "package demo; class Code { int one() { return 1; } }");
        String output = build.fail("check").getOutput();
        assertTrue(output.contains("lines covered ratio is 0.0"), output);
    }

    @Test
    void explainsAMinimumThatIsNotAShare() {
        String output = TestBuild.in(dir).apply("test-coverage,core:java", "testCoverage { minimumLineCoverage = 80.0 }")
                .fail("help").getOutput();
        assertTrue(output.contains("testCoverage.minimumLineCoverage is 80.0 but must be from 0 to 1"), output);
    }

    @Test
    void warnsWithoutItsPrerequisite() {
        String warning = "test-coverage has no effect in root project 'consumer', "
                + "because it has no Java plugin.";
        String output = TestBuild.in(dir).apply("test-coverage", "").run("help").getOutput();
        assertTrue(output.contains(warning), output);
        output = TestBuild.in(dir).apply("test-coverage", "afterEvaluate { apply plugin: 'java' }")
                .run("help").getOutput();
        assertFalse(output.contains("test-coverage has no effect"), output);
    }
}
