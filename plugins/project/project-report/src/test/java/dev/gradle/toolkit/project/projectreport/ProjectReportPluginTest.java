package dev.gradle.toolkit.project.projectreport;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ProjectReportPluginTest {
    @TempDir
    Path dir;

    @Test
    void reportsOfflineWithUnresolvableDependencies() {
        TestBuild build = TestBuild.in(dir).apply("project-report,core:java-library",
                        "version = '1'\ndependencies { api 'no.such:module:9'; implementation 'managed:lib' }")
                .file("settings.gradle", "rootProject.name = 'consumer'\ninclude 'sub'\n").file("sub/build.gradle", "");
        build.runReusingCache("projectReport", "--offline");
        String text = build.read("build/reports/project/project.md");
        assertTrue(text.startsWith("# consumer:consumer:1\n") || text.startsWith("# :consumer:1\n"), text);
        assertTrue(text.contains("- :sub") && text.contains("### api\n\n- no.such:module (9)")
                && text.contains("managed:lib (version managed elsewhere)") && text.contains("JavaLibraryPlugin"), text);
    }
}
