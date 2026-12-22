package dev.gradle.toolkit.cicd.cidetection;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class CiDetectionPluginTest {
    @TempDir
    Path dir;

    @Test
    void reportsLocalThenCi() {
        TestBuild build = TestBuild.in(dir).apply("ci-detection",
                "if (ciEnvironment.ci.get()) { println 'configured for CI' }");
        assertTrue(build.runReusingCache("ciInfo").getOutput().contains("provider: LOCAL\nbuild number: unknown"));
        build.env("GITHUB_ACTIONS", "true").env("GITHUB_RUN_NUMBER", "7").env("GITHUB_REF_NAME", "main");
        String output = build.run("ciInfo").getOutput();
        assertTrue(output.contains("configured for CI"), output);
        assertTrue(output.contains("provider: GITHUB_ACTIONS\nbuild number: 7\nbranch: main"), output);
    }
}
