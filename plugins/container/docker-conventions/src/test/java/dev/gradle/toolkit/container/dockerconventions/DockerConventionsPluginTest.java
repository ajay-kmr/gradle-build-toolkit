package dev.gradle.toolkit.container.dockerconventions;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.TaskOutcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DockerConventionsPluginTest {
    @TempDir
    Path dir;

    private TestBuild build(String extra) {
        TestBuild build = TestBuild.in(dir);
        Path docker = build.stubExecutable("docker", "");
        return build.apply("docker-conventions,core:java", """
                version = '1.0+abc'
                dockerConventions {
                    executable = '%s'
                    labels.put('note', 'a b; $(x)')
                    %s
                }
                """.formatted(docker, extra));
    }

    @Test
    void generatesNonRootDockerfile() {
        TestBuild build = build("");
        build.runReusingCache("dockerBuild");
        assertTrue(Files.exists(dir.resolve("build/docker/app.jar")));
        assertTrue(build.read("build/docker/Dockerfile").contains("\nUSER 10001:10001\nENTRYPOINT"));
        String arguments = build.read("stubs/docker.args");
        assertTrue(arguments.startsWith("build\n--file\n") && arguments.contains("--tag\nconsumer:1.0-abc\n")
                && arguments.contains("--label\nnote=a b; $(x)\n")
                && arguments.contains("--label\norg.opencontainers.image.version=1.0+abc\n"), arguments);
    }

    @Test
    void choosesBaseImageByJavaVersion() {
        String show = "}\ndef image = dockerConventions.baseImage\n"
                + "tasks.register('show') { doLast { println \"image: ${image.get()}\" } }\ndockerConventions {";
        assertTrue(build(show).run("show").getOutput()
                .contains("image: eclipse-temurin:" + Runtime.version().feature() + "-jre"));
        assertTrue(build(show + "}\njava { toolchain { languageVersion = JavaLanguageVersion.of(17) } }\ndockerConventions {")
                .run("show").getOutput().contains("image: eclipse-temurin:17-jre"));
    }

    private TestBuild springBoot(String extra) {
        TestBuild build = build(extra).javaSources();
        return build.file("build.gradle", build.read("build.gradle").replace("id 'java'",
                "id 'java'; id 'org.springframework.boot' version '" + System.getProperty("spring.boot.version") + "'"));
    }

    @Test
    void usesBootJarOfAnApplication() {
        BuildResult result = springBoot("").runReusingCache("dockerBuild");
        assertEquals(TaskOutcome.SUCCESS, result.task(":dockerBuild").getOutcome());
        assertEquals(TaskOutcome.UP_TO_DATE, result.task(":bootJar").getOutcome());
    }

    @Test
    void skipsProjectsThatAreNoApplication() {
        BuildResult result = springBoot("}\nbootJar { enabled = false }\ndockerConventions {").runReusingCache("dockerBuild");
        assertEquals(TaskOutcome.SKIPPED, result.task(":prepareDockerContext").getOutcome());
        assertEquals(TaskOutcome.SKIPPED, result.task(":dockerBuild").getOutcome());
        assertTrue(result.getOutput().contains(
                "Skipping :dockerBuild, because this project gets no container image: bootJar is disabled."));
        assertFalse(Files.exists(dir.resolve("stubs/docker.args")));
        // This is how spring-boot-library declares it.
        result = build("}\next['dev.gradle.toolkit.noContainerImage'] = 'it is a library'\ndockerConventions {")
                .runReusingCache("dockerBuild");
        assertTrue(result.getOutput().contains("no container image: it is a library."));
    }

    @Test
    void buildsWhatTheProjectChoseItselfWithoutBootJar() {
        String disabled = "}\nbootJar { enabled = false }\ndockerConventions { ";
        springBoot(disabled + "jar = tasks.named('jar').flatMap { it.archiveFile }").runReusingCache("dockerBuild");
        assertTrue(Files.exists(dir.resolve("build/docker/app.jar")));
        assertTrue(Files.exists(dir.resolve("stubs/docker.args")));
        TestBuild build = springBoot(disabled + "dockerfile = file('My.Dockerfile')").file("My.Dockerfile", "FROM scratch");
        assertEquals(TaskOutcome.SUCCESS, build.run("dockerBuild").task(":dockerBuild").getOutcome());
    }

    @Test
    void usesOwnDockerfile() {
        TestBuild build = build("dockerfile = file('My.Dockerfile')").file("My.Dockerfile", "FROM scratch");
        String output = build.run("dockerBuild").getOutput();
        assertFalse(output.contains(":prepareDockerContext"), output);
        assertTrue(build.read("stubs/docker.args").contains("--file\n" + dir.resolve("My.Dockerfile") + "\n"));
    }

    @Test
    void keepsLocalConfigurationOutOfTheImage() throws IOException {
        build("").file("src/main/resources/application.yml", "a: b")
                .file("src/main/resources/application-local.yml", "a: b").run("dockerBuild");
        try (ZipFile jar = new ZipFile(dir.resolve("build/docker/app.jar").toFile())) {
            assertNotNull(jar.getEntry("application.yml"));
            assertNull(jar.getEntry("application-local.yml"));
        }
    }
}
