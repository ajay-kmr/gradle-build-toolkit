package dev.gradle.toolkit.testing.testreporting;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TestReportingPluginTest {
    @TempDir
    Path dir;

    @Test
    void summarizesPassingAndFailingRuns() {
        TestBuild build = TestBuild.in(dir).apply("core:java,test-reporting",
                "testing { suites { test { useJUnitJupiter('5.11.4') } } }").javaSources();
        build.runReusingCache("test");
        assertEquals("{\n  \"tests\" : 1,\n  \"passed\" : 1,\n  \"failed\" : 0,\n  \"skipped\" : 0,\n  \"failures\" : [ ]\n}\n",
                build.read("build/reports/test-summary/summary.json"));
        build.file("src/test/java/demo/DemoTest.java", build.read("src/test/java/demo/DemoTest.java").replace("(1,", "(2,"));
        build.fail("test");
        assertEquals("{\n  \"tests\" : 1,\n  \"passed\" : 0,\n  \"failed\" : 1,\n  \"skipped\" : 0,\n  \"failures\" : [\n"
                + "    \"demo.DemoTest.returnsOne()\"\n  ]\n}\n", build.read("build/reports/test-summary/summary.json"));
    }
}
