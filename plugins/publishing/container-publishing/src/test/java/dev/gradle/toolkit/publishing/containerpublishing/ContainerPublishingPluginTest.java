package dev.gradle.toolkit.publishing.containerpublishing;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.TaskOutcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContainerPublishingPluginTest {
    @TempDir
    Path dir;

    private TestBuild build(String image, boolean allowPush) {
        return TestBuild.in(dir).apply("core:java,container-publishing", """
                version = '1.0+abc'
                containerPublishing {
                    image = '%s/team/app'
                    baseImage = 'scratch'
                    allowPush = %s
                }
                jib { allowInsecureRegistries = true; container { mainClass = 'demo.A' } }
                """.formatted(image, allowPush)).file("src/main/java/demo/A.java", "package demo; class A { }");
    }

    @Test
    void pushesNothingWithoutOptIn() throws IOException {
        try (FakeRegistry registry = new FakeRegistry()) {
            TestBuild build = build(registry.address(), false);
            assertTrue(build.fail("publishContainer").getOutput().contains("containerPublishing.allowPush"));
            assertTrue(build.fail("jib").getOutput().contains("containerPublishing.allowPush"));
            assertEquals(List.of(), registry.requests());
            assertFalse(build.run("build", "--dry-run").getOutput().contains(":jib"));
        }
    }

    @Test
    void pushesTagsWhenEnabled() throws IOException {
        try (FakeRegistry registry = new FakeRegistry()) {
            String output = build(registry.address(), true).run("publishContainer").getOutput();
            assertTrue(registry.requests().contains("PUT /v2/team/app/manifests/1.0-abc"), registry.requests().toString());
            assertTrue(output.contains("Configuration cache entry discarded"), output);
        }
    }

    @Test
    void publishesOnlySpringBootApplications() throws IOException {
        try (FakeRegistry registry = new FakeRegistry()) {
            TestBuild build = build(registry.address(), true);
            String script = build.read("build.gradle").replace("id 'java'",
                    "id 'java'; id 'org.springframework.boot' version '" + System.getProperty("spring.boot.version") + "'");
            BuildResult result = build.file("build.gradle", script + "bootJar { enabled = false }\n").run("publishContainer");
            assertEquals(TaskOutcome.SKIPPED, result.task(":jib").getOutcome());
            assertTrue(result.getOutput().contains(
                    "Skipping :jib, because this project gets no container image: bootJar is disabled."));
            // Nothing is pushed, so it does not matter that pushing is not enabled.
            build.file("build.gradle", script.replace("allowPush = true", "allowPush = false")
                    + "bootJar { enabled = false }\n").run("publishContainer", "jibBuildTar");
            assertEquals(List.of(), registry.requests());
            build.file("build.gradle", script).run("publishContainer");
            assertTrue(registry.requests().contains("PUT /v2/team/app/manifests/1.0-abc"), registry.requests().toString());
        }
    }

    @Test
    void skipsDeclaredLibraries() throws IOException {
        try (FakeRegistry registry = new FakeRegistry()) {
            TestBuild build = build(registry.address(), true);
            // This is how spring-boot-library declares it.
            build.file("build.gradle", build.read("build.gradle")
                    + "ext['dev.gradle.toolkit.noContainerImage'] = 'it is a library'\n");
            assertTrue(build.run("publishContainer").getOutput().contains("no container image: it is a library."));
            assertEquals(List.of(), registry.requests());
        }
    }

    @Test
    void warnsWithoutItsPrerequisite() {
        String warning = "container-publishing has no effect in root project 'consumer', "
                + "because it has no Java plugin.";
        String output = TestBuild.in(dir).apply("container-publishing", "").run("help").getOutput();
        assertTrue(output.contains(warning), output);
        output = TestBuild.in(dir).apply("container-publishing", "afterEvaluate { apply plugin: 'java' }")
                .run("help").getOutput();
        assertFalse(output.contains("container-publishing has no effect"), output);
    }
}
