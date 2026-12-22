package dev.gradle.toolkit.dependency.licensecompliance;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LicenseCompliancePluginTest {
    @TempDir
    Path dir;

    private TestBuild build(String configuration) {
        TestBuild build = TestBuild.in(dir).apply("core:java,license-compliance", """
                repositories { maven { url = 'repo' } }
                dependencies { implementation 'g:mit:1'; implementation 'g:gpl:1' }
                """ + configuration).mavenModule("g:mit:1").mavenModule("g:gpl:1");
        license(build, "mit", "MIT License");
        license(build, "gpl", "GNU GENERAL PUBLIC LICENSE, Version 3");
        return build;
    }

    private static void license(TestBuild build, String module, String name) {
        String pom = "repo/g/" + module + "/1/" + module + "-1.pom";
        build.file(pom, build.read(pom).replace("<dependencies>",
                "<licenses><license><name>" + name + "</name></license></licenses><dependencies>"));
    }

    @Test
    void reportsWithoutAllowList() {
        TestBuild build = build("");
        assertTrue(build.run("checkLicenses").getOutput().contains("Configuration cache entry discarded"));
        assertTrue(build.read("build/reports/dependency-license/licenses.json").contains("MIT License"));
        assertFalse(build.run("build", "--dry-run").getOutput().contains("icense"));
    }

    @Test
    void rejectsLicenseOutsideAllowList() {
        TestBuild build = build("licenseCompliance { allowedLicenses = ['MIT License'] }");
        build.fail("checkLicenses");
        String rejected = build.read("build/reports/dependency-license/dependencies-without-allowed-license.json");
        assertTrue(rejected.contains("g:gpl") && !rejected.contains("g:mit"), rejected);
        build.file("build.gradle", build.read("build.gradle").replace("['MIT License']", "['MIT License', 'GNU GENERAL.*']"));
        build.run("checkLicenses");
    }
}
