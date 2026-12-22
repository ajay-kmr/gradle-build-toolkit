package dev.gradle.toolkit.publishing.helmpublishing;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HelmPublishingPluginTest {
    @TempDir
    Path dir;

    /**
     * Writes the package where Helm would: named after the chart name and version in the directory it is given.
     */
    private static final String HELM = """
            if [ "$1" = package ]; then
                for a in "$@"; do
                    if [ "$last" = --destination ]; then out="$a"; fi
                    if [ "$last" = --version ]; then version="$a"; fi
                    last="$a"
                done
                name=$(sed -n 's/^name: *//p' "$last/Chart.yaml")
                echo chart > "$out/$name-$version.tgz"
            fi
            """;

    private TestBuild build(String helm, String configuration) {
        TestBuild build = TestBuild.in(dir);
        return build.file("src/main/helm/Chart.yaml", "apiVersion: v2\nname: app\nversion: 1.0.0\n")
                .apply("helm-publishing", "version = '9.9.9'\nhelmPublishing {\nexecutable = '"
                        + build.stubExecutable("helm", helm) + "'\n" + configuration + "\n}");
    }

    @Test
    void packagesWithoutPushing() {
        TestBuild build = build(HELM, "appVersion = '7'");
        build.runReusingCache("helmPackage");
        assertTrue(Files.exists(dir.resolve("build/helm/charts/app-1.0.0.tgz")), "name and version come from Chart.yaml");
        String arguments = build.read("stubs/helm.args");
        assertTrue(arguments.contains("lint\n") && arguments.contains("--app-version\n7\n"), arguments);
        assertTrue(build.fail("helmPush").getOutput().contains("helmPublishing.allowPush"));
        assertFalse(build.read("stubs/helm.args").contains("push\n"));
        assertFalse(build.run("build", "--dry-run").getOutput().contains(":helm"));
    }

    @Test
    void pushesOnlyCurrentPackage() {
        TestBuild build = build(HELM, "allowPush = true; registry = 'oci://r.example/charts'\n"
                + "chartVersion = providers.gradleProperty('cv')");
        build.run("helmPush");
        build.run("helmPush", "-Pcv=2.0.0");
        assertTrue(build.read("stubs/helm.args").endsWith("push\n" + dir.resolve("build/helm/charts/app-2.0.0.tgz")
                + "\noci://r.example/charts\n"), build.read("stubs/helm.args"));
    }

    @Test
    void lintsWithoutPackagingAndReportsHelmOutput() {
        TestBuild build = build("echo 'parse error in c.yaml'; exit 1", "");
        String output = build.fail("helmLint").getOutput();
        assertTrue(output.contains("parse error in c.yaml"), output);
        assertFalse(build.read("stubs/helm.args").contains("package\n"));
    }

    @Test
    void stopsAfterTimeout() {
        String output = build("exec sleep 60", "timeoutSeconds = 1").fail("helmLint").getOutput();
        assertTrue(output.contains("Timeout has been exceeded"), output);
    }

    @Test
    void acceptsUpstreamConfiguration() {
        TestBuild build = build(HELM, "");
        build.file("build.gradle", build.read("build.gradle") + "\nhelm { charts { main { chartVersion = '3.0.0' } } }\n");
        build.run("helmPackage");
        assertTrue(Files.exists(dir.resolve("build/helm/charts/app-3.0.0.tgz")));
    }
}
