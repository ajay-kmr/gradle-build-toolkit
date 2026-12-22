package dev.gradle.toolkit.dependency.dependencypolicy;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DependencyPolicyPluginTest {
    @TempDir
    Path dir;

    private TestBuild build(String dependencies) {
        return TestBuild.in(dir).apply("core:java,dependency-policy", """
                        repositories { maven { url = 'repo' } }
                        dependencies { %s }
                        dependencyPolicy { bannedModules = ['g:bad', 'old.*:*', 'g:ok:0.*'] }
                        """.formatted(dependencies)).mavenModule("g:bad:1").mavenModule("g:ok:1").mavenModule("g:ok:2-SNAPSHOT")
                .mavenModule("g:via:1", "g:bad:1");
    }

    @Test
    void acceptsCompliantDependencies() {
        build("implementation 'g:ok:1'").runReusingCache("check");
    }

    @Test
    void namesTransitiveModuleVersionAndConfiguration() {
        String output = build("runtimeOnly 'g:via:1'").fail("check").getOutput();
        assertTrue(output.contains("runtimeClasspath: g:bad:1 is banned by 'g:bad' (required by g:via:1)"), output);
    }

    @Test
    void rejectsDynamicAndSnapshotVersions() {
        String output = build("runtimeOnly 'g:ok:[1,)'").fail("check").getOutput();
        assertTrue(output.contains("g:ok:[1,) requests a dynamic version") && output.contains("is a snapshot"), output);
    }

    @Test
    void rejectsPatternsThatCanMatchNothing() {
        for (String pattern : new String[]{"bad", "g:bad:1:jar", "g: bad", ""}) {
            TestBuild build = build("implementation 'g:bad:1'");
            build.file("build.gradle", build.read("build.gradle").replace("'old.*:*'", "'" + pattern + "'"));
            String output = build.fail("check").getOutput();
            assertTrue(output.contains("dependencyPolicy.bannedModules contains '" + pattern + "'"), output);
        }
    }

    @Test
    void warnsWithoutItsPrerequisite() {
        String warning = "dependency-policy has no effect in root project 'consumer', "
                + "because it has no Java plugin.";
        String output = TestBuild.in(dir).apply("dependency-policy", "").run("help").getOutput();
        assertTrue(output.contains(warning), output);
        output = TestBuild.in(dir).apply("dependency-policy", "afterEvaluate { apply plugin: 'java' }")
                .run("help").getOutput();
        assertFalse(output.contains("dependency-policy has no effect"), output);
    }
}
