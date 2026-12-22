package dev.gradle.toolkit.quality.staticanalysis;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StaticAnalysisPluginTest {
    @TempDir
    Path dir;

    @Test
    void failsForBugAtReportLevelAndLinksReport() {
        TestBuild build = TestBuild.in(dir).apply("static-analysis,core:java", "staticAnalysis { effort = 'max' }")
                .file("src/main/java/demo/Ok.java", "package demo; class Ok { }");
        build.runReusingCache("check");
        build.file("src/main/java/demo/Bug.java", """
                package demo;
                
                class Bug {
                    int length() {
                        String text = null;
                        return text.length();
                    }
                }
                """);
        String output = build.fail("check").getOutput();
        assertTrue(output.contains("build/reports/spotbugs/main.html"), output);
        assertTrue(Files.exists(dir.resolve("build/reports/spotbugs/main.html")));
    }

    @Test
    void warnsWithoutItsPrerequisite() {
        String warning = "static-analysis has no effect in root project 'consumer', "
                + "because it has no Java plugin.";
        String output = TestBuild.in(dir).apply("static-analysis", "").run("help").getOutput();
        assertTrue(output.contains(warning), output);
        output = TestBuild.in(dir).apply("static-analysis", "afterEvaluate { apply plugin: 'java' }")
                .run("help").getOutput();
        assertFalse(output.contains("static-analysis has no effect"), output);
    }
}
