package dev.gradle.toolkit.dependency.dependencyupdates;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DependencyUpdatesPluginTest {
    @TempDir
    Path dir;

    @Test
    void recognizesPreReleases() {
        for (String version : List.of("1.0-rc1", "1.0.0-RC.2", "2.0-M1", "1.0-alpha", "1-SNAPSHOT", "1.0.Beta3", "3.0-dev-12")) {
            assertTrue(DependencyUpdatesPlugin.isPreRelease(version), version);
        }
        for (String version : List.of("1.0", "33.0-jre", "1.0.Final", "2.1.0.202411261347-r", "1.0-android")) {
            assertFalse(DependencyUpdatesPlugin.isPreRelease(version), version);
        }
    }

    @Test
    void ignoresReleaseCandidatesByDefault() {
        TestBuild build = TestBuild.in(dir).apply("core:java,dependency-updates", """
                repositories { maven { url = 'repo' } }
                dependencies { implementation 'g:a:1.0'; implementation 'g:b:1.0' }
                dependencyUpdateChecks { includePreReleases = providers.gradleProperty('pre').present }
                """).mavenModule("g:a:1.0").mavenModule("g:a:1.1-rc1").mavenModule("g:b:1.0").mavenModule("g:b:1.2");
        String output = build.run("dependencyUpdates").getOutput();
        assertTrue(output.contains("g:b [1.0 -> 1.2]") && !output.contains("1.1-rc1"), output);
        assertTrue(output.contains("Configuration cache entry discarded"), output);
        assertTrue(build.run("dependencyUpdates", "-Ppre").getOutput().contains("g:a [1.0 -> 1.1-rc1]"));
        assertFalse(build.run("build", "--dry-run").getOutput().contains(":dependencyUpdates"));
    }
}
