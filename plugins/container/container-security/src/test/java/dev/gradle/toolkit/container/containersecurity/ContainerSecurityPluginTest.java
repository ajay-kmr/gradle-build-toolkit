package dev.gradle.toolkit.container.containersecurity;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContainerSecurityPluginTest {
    @TempDir
    Path dir;

    private TestBuild build(String script, String extra) {
        TestBuild build = TestBuild.in(dir);
        return build.apply("container-security", "containerSecurity { executable = '"
                + build.stubExecutable("trivy", script) + "'\n" + extra + " }");
    }

    @Test
    void passesSeveritiesFromThreshold() {
        TestBuild build = build("", "image = 'team/app:1'; failOnSeverity = 'medium'");
        build.runReusingCache("scanContainer");
        String arguments = build.read("stubs/trivy.args");
        assertTrue(arguments.contains("--severity\nMEDIUM,HIGH,CRITICAL\n") && arguments.endsWith("team/app:1\n"), arguments);
    }

    @Test
    void failsOnFindingsAndKeepsReport() {
        TestBuild build = build("echo found > \"$6\"; exit 42", "image = 'team/app:1'");
        String output = build.fail("scanContainer").getOutput();
        assertTrue(output.contains("severity HIGH or higher in team/app:1"), output);
        assertEquals("found\n", build.read("build/reports/container-security/trivy.json"));
    }

    @Test
    void explainsMistakes() {
        assertTrue(build("", "").fail("scanContainer").getOutput().contains("containerSecurity.image"));
        assertTrue(build("", "image = 'a'; failOnSeverity = 'bad'").fail("scanContainer").getOutput()
                .contains("must be one of"));
    }
}
