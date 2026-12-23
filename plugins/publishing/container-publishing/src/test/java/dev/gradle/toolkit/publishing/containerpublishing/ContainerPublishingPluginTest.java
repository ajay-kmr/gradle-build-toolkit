package dev.gradle.toolkit.publishing.containerpublishing;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.TaskOutcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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

    @Test
    void keepsLocalConfigurationOutOfTheImage() {
        TestBuild build = build("registry.example.com", false)
                .file("src/main/resources/application.yml", "a: b")
                .file("src/main/resources/application-local.yml", "a: b")
                .file("src/main/resources/config/application-local.properties", "a=b")
                .file("src/main/jib/etc/application-local.yaml", "a: b");
        String script = build.read("build.gradle") + """
                tasks.register('unpackImage', Copy) { from tarTree('build/jib-image.tar'); into 'build/image' }
                tasks.register('unpackLayers', Copy) {
                    from { fileTree('build/image').matching { include '*.tar.gz' }.collect { tarTree(it) } }
                    into 'build/layers'
                    duplicatesStrategy = 'include'
                }
                """;
        for (String mode : new String[]{"exploded", "packaged"}) {
            build.file("build.gradle", script + "jib.containerizingMode = '" + mode + "'\n");
            build.run("clean", "jibBuildTar");
            build.run("unpackImage");
            build.run("unpackLayers");
            List<String> files = files(dir.resolve("build/layers"));
            assertTrue(files.stream().noneMatch(name -> name.startsWith("application-local")), mode + files);
            assertTrue(files.contains(mode.equals("exploded") ? "application.yml" : "consumer-1.0+abc.jar"), mode + files);
        }
        try (ZipFile jar = new ZipFile(dir.resolve("build/libs/consumer-1.0+abc.jar").toFile())) {
            assertNotNull(jar.getEntry("application.yml"));
            assertNull(jar.getEntry("application-local.yml"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        build.file("build.gradle", script);
        build.run("clean", "jibBuildTar", "-PincludeLocalConfiguration=true");
        build.run("unpackImage");
        build.run("unpackLayers");
        assertTrue(files(dir.resolve("build/layers")).contains("application-local.yml"));
    }

    private static List<String> files(Path directory) {
        try (Stream<Path> files = Files.walk(directory)) {
            return files.filter(Files::isRegularFile).map(file -> file.getFileName().toString()).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
