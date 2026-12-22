package dev.gradle.toolkit.testing.integrationtest;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.TaskOutcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IntegrationTestPluginTest {
    @TempDir
    Path dir;

    @Test
    void separatesIntegrationTests() {
        TestBuild build = TestBuild.in(dir).apply("core:java,integration-test",
                "testing { suites { test { useJUnitJupiter('5.11.4') } } }").javaSources();
        build.file("src/integrationTest/java/demo/DemoIT.java", """
                package demo;
                
                class DemoIT {
                    @org.junit.jupiter.api.Test
                    void usesMainClasses() {
                        org.junit.jupiter.api.Assertions.assertEquals(1, Demo.one());
                    }
                }
                """);
        assertNull(build.run("test").task(":integrationTest"));
        BuildResult first = build.run("integrationTest", "test", "--rerun-tasks");
        assertEquals(TaskOutcome.SUCCESS, first.task(":integrationTest").getOutcome());
        var order = first.getTasks().stream().map(task -> task.getPath()).toList();
        assertTrue(order.indexOf(":test") < order.indexOf(":integrationTest"), order.toString());
        assertTrue(build.runReusingCache("check").task(":integrationTest") != null);
    }

    @Test
    void warnsWithoutItsPrerequisite() {
        String warning = "integration-test has no effect in root project 'consumer', "
                + "because it has no Java plugin.";
        String output = TestBuild.in(dir).apply("integration-test", "").run("help").getOutput();
        assertTrue(output.contains(warning), output);
        output = TestBuild.in(dir).apply("integration-test", "afterEvaluate { apply plugin: 'java' }")
                .run("help").getOutput();
        assertFalse(output.contains("integration-test has no effect"), output);
    }
}
