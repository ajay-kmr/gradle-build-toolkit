package dev.gradle.toolkit.quality.codequality;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.gradle.testkit.runner.TaskOutcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CodeQualityPluginTest {
    @TempDir
    Path dir;

    private static final String BAD = "package demo;\n\nclass Bad {\n    void x() {\n        %s\n    }\n}\n";

    @Test
    void acceptsCleanCodeAndFindsViolations() {
        TestBuild build = TestBuild.in(dir).apply("code-quality,core:java", "").javaSources();
        assertTrue(build.runReusingCache("checkstyleMain", "pmdMain").task(":pmdMain").getOutcome() != TaskOutcome.SKIPPED);
        build.file("src/main/java/demo/Bad.java", BAD.formatted("if (true) return;"));
        String output = build.fail("checkstyleMain", "pmdMain", "--continue").getOutput();
        assertTrue(output.contains("[NeedBraces]"), output);
        build.file("src/main/java/demo/Bad.java", BAD.formatted("int total = 1;"));
        output = build.fail("checkstyleMain", "pmdMain", "--continue").getOutput();
        assertTrue(output.contains("UnusedLocalVariable"), output);
    }

    @Test
    void usesCustomRules() {
        TestBuild build = TestBuild.in(dir).apply("code-quality,core:java",
                        "codeQuality { checkstyleConfig = file('mine.xml') }").javaSources()
                .file("mine.xml", """
                        <?xml version="1.0"?>
                        <!DOCTYPE module PUBLIC "-//Checkstyle//DTD Checkstyle Configuration 1.3//EN"
                            "https://checkstyle.org/dtds/configuration_1_3.dtd">
                        <module name="Checker"><module name="TreeWalker"><module name="TypeName">
                            <property name="format" value="^X.*$"/></module></module></module>
                        """)
                .file("src/main/java/demo/Bad.java", BAD.formatted("if (true) return;"));
        String output = build.fail("checkstyleMain").getOutput();
        assertTrue(output.contains("[TypeName]") && !output.contains("[NeedBraces]"), output);
    }

    @Test
    void warnsWithoutItsPrerequisite() {
        String warning = "code-quality has no effect in root project 'consumer', "
                + "because it has no Java plugin.";
        String output = TestBuild.in(dir).apply("code-quality", "").run("help").getOutput();
        assertTrue(output.contains(warning), output);
        output = TestBuild.in(dir).apply("code-quality", "afterEvaluate { apply plugin: 'java' }")
                .run("help").getOutput();
        assertFalse(output.contains("code-quality has no effect"), output);
    }
}
