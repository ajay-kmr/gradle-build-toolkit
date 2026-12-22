package dev.gradle.toolkit.quality.licenseheader;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LicenseHeaderPluginTest {
    @TempDir
    Path dir;

    private static final String SOURCE = "package demo;\n\nclass A {}\n";

    @Test
    void checksWithoutChangingAndAppliesOnRequest() {
        TestBuild build = TestBuild.in(dir).apply("license-header,core:java",
                "licenseHeader { header = '/* Copyright Example */' }").file("src/main/java/demo/A.java", SOURCE);
        assertTrue(build.fail("check").getOutput().contains("A.java"));
        assertEquals(SOURCE, build.read("src/main/java/demo/A.java"));
        build.run("applyLicenseHeader");
        assertEquals("/* Copyright Example */\n" + SOURCE, build.read("src/main/java/demo/A.java"));
        build.runReusingCache("check");
    }

    @Test
    void explainsMissingHeader() {
        TestBuild build = TestBuild.in(dir).apply("license-header,core:java", "");
        assertTrue(build.fail("check").getOutput().contains("Set licenseHeader.header"));
    }

    @Test
    void needsAJavaPlugin() {
        TestBuild build = TestBuild.in(dir).apply("license-header,core:base", "licenseHeader { header = '/* c */' }");
        for (String task : new String[]{"check", "checkLicenseHeader", "applyLicenseHeader"}) {
            String output = build.fail(task).getOutput();
            assertTrue(output.contains("root project 'consumer' has no Java plugin"), output);
        }
        build.run("help");
    }
}
