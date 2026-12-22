package dev.gradle.toolkit.dependency.dependencysecurity;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DependencySecurityPluginTest {
    @TempDir
    Path dir;

    @Test
    void staysOutOfCheckAndPassesSettings() {
        TestBuild build = TestBuild.in(dir).apply("core:java,dependency-security", """
                dependencySecurity { failOnCvss = 4.5f }
                dependencyCheck { data { directory = layout.buildDirectory.dir('nvd').get().asFile.path } }
                def threshold = dependencyCheck.failBuildOnCVSS
                tasks.register('show') { doLast { println "threshold ${threshold.get()}" } }
                """);
        assertTrue(build.run("show").getOutput().contains("threshold 4.5"));
        String output = build.runReusingCache("check").getOutput();
        assertFalse(output.contains("dependencyCheck") || build.path("build/nvd").toFile().exists(), output);
    }

    @Test
    void declaresConfigurationCacheException() {
        TestBuild build = TestBuild.in(dir).apply("core:java,dependency-security", """
                dependencySecurity { autoUpdate = false }
                dependencyCheck { data { directory = layout.buildDirectory.dir('nvd').get().asFile.path } }
                """);
        // Without a database the scan itself cannot succeed, and downloading one is too slow for a test.
        String output = build.fail("scanDependencies").getOutput();
        assertTrue(output.contains("Configuration cache entry discarded"), output);
    }
}
