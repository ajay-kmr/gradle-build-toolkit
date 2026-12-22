package dev.gradle.toolkit.build.buildcompatibility;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.gradle.testfixtures.ProjectBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuildCompatibilityPluginTest {
    @TempDir
    Path dir;

    @Test
    void comparesVersionsInclusively() {
        var extension = ProjectBuilder.builder().build().getObjects().newInstance(BuildCompatibilityExtension.class);
        extension.getMinimumGradle().set("9.9");
        extension.getMaximumGradle().set("9.10");
        extension.getMinimumJava().set(21);
        extension.getMaximumJava().set(25);
        assertEquals(0, BuildCompatibilityPlugin.problems(extension, "9.9", 25).size());
        assertEquals(0, BuildCompatibilityPlugin.problems(extension, "9.10", 21).size());
        assertEquals(2, BuildCompatibilityPlugin.problems(extension, "9.8", 26).size());
        assertEquals(2, BuildCompatibilityPlugin.problems(extension, "9.11", 17).size());
    }

    @Test
    void failsWithCurrentAndRequiredVersion() {
        TestBuild build = TestBuild.in(dir).apply("build-compatibility", "buildCompatibility { minimumGradle = '99.0' }");
        assertTrue(build.fail("help").getOutput().matches("(?s).*runs on Gradle [0-9.]+ but requires 99\\.0.*"));
        build.apply("build-compatibility", "buildCompatibility { minimumGradle = '8.0'; minimumJava = 17 }");
        build.runReusingCache("help");
    }
}
