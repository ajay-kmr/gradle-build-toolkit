package dev.gradle.toolkit.build.buildperformance;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class BuildPerformancePluginTest {
    @TempDir
    Path dir;

    @Test
    void reportsEveryRunIncludingReusedConfiguration() throws IOException {
        TestBuild build = TestBuild.in(dir).apply("core:java,build-performance",
                "tasks.register('broken') { doLast { throw new GradleException('x') } }").javaSources();
        String report = "build/reports/build-performance/tasks.json";
        build.run("classes");
        assertTrue(build.read(report).contains("\"outcome\" : \"executed\""));
        Files.delete(dir.resolve(report));
        build.runReusingCache("classes");
        assertTrue(build.read(report).contains("\"task\" : \":compileJava\",\n      \"outcome\" : \"up-to-date\""),
                build.read(report));
        build.fail("broken");
        assertTrue(build.read(report).contains("\"outcome\" : \"failed\""));
    }
}
