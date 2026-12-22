package dev.gradle.toolkit.security.secretdetection;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class SecretDetectionPluginTest {
    @TempDir
    Path dir;

    private TestBuild build(String script) {
        TestBuild build = TestBuild.in(dir);
        return build.apply("secret-detection",
                "secretDetection { executable = '" + build.stubExecutable("gitleaks", script) + "' }");
    }

    @Test
    void asksForRedactedReport() {
        TestBuild build = build("exit 0");
        build.runReusingCache("detectSecrets");
        String arguments = build.read("stubs/gitleaks.args");
        assertTrue(arguments.startsWith("dir\n") && arguments.contains("--redact\n")
                && arguments.contains("--report-path\n"), arguments);
    }

    @Test
    void separatesFindingsFromErrors() {
        assertTrue(build("exit 42").fail("detectSecrets").getOutput().contains("Gitleaks found possible secrets"));
        assertTrue(build("echo broken >&2; exit 1").fail("detectSecrets").getOutput().contains("exit code 1.\nbroken")
                || build("echo broken >&2; exit 1").fail("detectSecrets").getOutput().contains("broken"));
    }

    @Test
    void explainsMissingExecutable() {
        TestBuild build = TestBuild.in(dir).apply("secret-detection", "secretDetection { executable = 'no-gitleaks' }");
        String output = build.fail("detectSecrets").getOutput();
        assertTrue(output.contains("Cannot start 'no-gitleaks'") && output.contains("secretDetection.executable"), output);
    }
}
