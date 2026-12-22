package dev.gradle.toolkit.project.environmentconfig;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnvironmentConfigPluginTest {
    @TempDir
    Path dir;

    @Test
    void mergesYaml() {
        TestBuild build = TestBuild.in(dir).apply("environment-config", "")
                .file("config/application.yaml", "db:\n  host: a\n  port: 1\n")
                .file("config/application-prod.yaml", "db:\n  host: b\n");
        build.runReusingCache("generateEnvironmentConfig", "-Penvironment=prod");
        assertEquals("db:\n  host: b\n  port: 1\n", build.read("build/environment/application.yaml"));
    }

    @Test
    void mergesPropertiesAndExplainsMistakes() {
        TestBuild build = TestBuild.in(dir).apply("environment-config", "")
                .file("config/application.properties", "a=1\nb=1\n").file("config/application-dev.properties", "b=2\n");
        build.run("generateEnvironmentConfig", "-Penvironment=dev");
        assertEquals("a=1\nb=2\n", build.read("build/environment/application.properties"));
        assertTrue(build.fail("generateEnvironmentConfig", "-Penvironment=qa").getOutput()
                .contains("config/application-qa.properties"));
        assertTrue(build.fail("generateEnvironmentConfig").getOutput().contains("-Penvironment=<name>"));
    }

    @Test
    void rejectsBooleanWordsUnlessAllowed() {
        TestBuild build = TestBuild.in(dir).apply("environment-config", "")
                .file("config/application.yaml", "a: 1\n").file("config/application-prod.yaml", "a: off\n");
        String output = build.fail("generateEnvironmentConfig", "-Penvironment=prod").getOutput();
        assertTrue(output.contains("application-prod.yaml at line 1, column 4: unquoted 'off'"), output);
        build.apply("environment-config", "environmentConfig { allowBooleanWords = true }")
                .run("generateEnvironmentConfig", "-Penvironment=prod");
        assertEquals("a: \"off\"\n", build.read("build/environment/application.yaml"));
    }
}
