package dev.gradle.toolkit.testing.testconventions;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TestConventionsPluginTest {
    @TempDir
    Path dir;

    @Test
    void runsJUnitWithoutFurtherConfiguration() {
        TestBuild build = TestBuild.in(dir).apply("test-conventions,core:java", "").javaSources();
        build.runReusingCache("test");
        assertTrue(Files.exists(dir.resolve("build/test-results/test/TEST-demo.DemoTest.xml")));
        build.file("src/test/java/demo/DemoTest.java", build.read("src/test/java/demo/DemoTest.java").replace("(1,", "(2,"));
        assertTrue(build.fail("test").getOutput().contains("expected: <2> but was: <1>"));
    }

    private static final String SHOW = """
            tasks.register('show') {
                def forks = tasks.test.maxParallelForks
                def junit = new TreeMap(tasks.test.systemProperties.findAll { it.key.startsWith('junit.') }).toString()
                doLast { println "forks=$forks junit=$junit" }
            }
            """;

    @Test
    void runsTestProcessesInParallelByDefault() {
        TestBuild build = TestBuild.in(dir).apply("test-conventions,core:java", SHOW);
        int half = Math.max(1, Runtime.getRuntime().availableProcessors() / 2);
        String output = build.run("show").getOutput();
        assertTrue(output.contains("forks=" + half + " junit=[:]"), output);
        output = build.run("show", "-PtestMaxParallelForks=3", "-PtestJunitParallel=all").getOutput();
        assertTrue(output.contains("forks=3 junit=[junit.jupiter.execution.parallel.enabled:true, "
                + "junit.jupiter.execution.parallel.mode.classes.default:concurrent, "
                + "junit.jupiter.execution.parallel.mode.default:concurrent]"), output);
    }

    @Test
    void buildScriptOverridesTheGradleProperties() {
        TestBuild build = TestBuild.in(dir).apply("test-conventions,core:java", SHOW + """
                testConventions {
                    maxParallelForks = 2
                    junitParallel = 'classes'
                }
                """).javaSources();
        String output = build.run("show", "test", "-PtestMaxParallelForks=5", "-PtestJunitParallel=all").getOutput();
        assertTrue(output.contains("forks=2 junit=[junit.jupiter.execution.parallel.enabled:true, "
                + "junit.jupiter.execution.parallel.mode.classes.default:concurrent, "
                + "junit.jupiter.execution.parallel.mode.default:same_thread]"), output);
        assertTrue(Files.exists(dir.resolve("build/test-results/test/TEST-demo.DemoTest.xml")));
    }

    @Test
    void leavesTheJunitVersionToAPlatformWhenItIsEmpty() {
        TestBuild build = TestBuild.in(dir).apply("test-conventions,core:java", """
                testConventions { junitVersion = '' }
                dependencies { testImplementation platform('org.junit:junit-bom:5.10.2') }
                """);
        String output = build.run("dependencyInsight", "--dependency", "org.junit.jupiter:junit-jupiter",
                "--configuration", "testRuntimeClasspath").getOutput();
        assertTrue(output.contains("org.junit.jupiter:junit-jupiter:5.10.2"), output);
        assertFalse(output.contains("5.11.4"), output);
    }

    @Test
    void rejectsAnUnknownJunitParallelValue() {
        String output = TestBuild.in(dir).apply("test-conventions,core:java", "")
                .fail("test", "-PtestJunitParallel=methods").getOutput();
        assertTrue(output.contains("testConventions.junitParallel must be 'none', 'classes' or 'all', "
                + "but is 'methods'."), output);
    }

    @Test
    void warnsWithoutItsPrerequisite() {
        String warning = "test-conventions has no effect in root project 'consumer', "
                + "because it has no Java plugin.";
        String output = TestBuild.in(dir).apply("test-conventions", "").run("help").getOutput();
        assertTrue(output.contains(warning), output);
        output = TestBuild.in(dir).apply("test-conventions", "afterEvaluate { apply plugin: 'java' }")
                .run("help").getOutput();
        assertFalse(output.contains("test-conventions has no effect"), output);
    }
}
