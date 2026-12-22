package dev.gradle.toolkit.quality.documentationcheck;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentationCheckPluginTest {
    @TempDir
    Path dir;

    @Test
    void checksDocumentsAndLinks() {
        TestBuild build = TestBuild.in(dir).apply("core:base,documentation-check",
                        "documentationCheck { requiredDocuments.add('CHANGELOG.md') }")
                .file("README.md", "# A\n\nSee [docs](docs/my%20guide.md#start).\n").file("docs/my guide.md", "[up](../README.md)")
                .file("CHANGELOG.md", "");
        build.runReusingCache("check");
        build.file("docs/my guide.md", "x\n[gone](gone.md)\n").file("build.gradle",
                build.read("build.gradle").replace("CHANGELOG", "SECURITY"));
        String output = build.fail("check").getOutput();
        assertTrue(output.contains("docs/my guide.md:2: the link target 'gone.md' does not exist"), output);
        assertTrue(output.contains("SECURITY.md: the required document does not exist"), output);
    }
}
