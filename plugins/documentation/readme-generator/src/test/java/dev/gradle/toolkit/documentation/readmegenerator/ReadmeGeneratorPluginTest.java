package dev.gradle.toolkit.documentation.readmegenerator;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReadmeGeneratorPluginTest {
    @TempDir
    Path dir;

    @Test
    void changesOwnReadmeOnlyOnRequest() {
        TestBuild build = TestBuild.in(dir).apply("readme-generator",
                        "version = '2'\nreadmeGenerator { values.put('owner', 'team-a') }")
                .file("README.template.md", "# {{project.name}} {{ project.version }} by {{owner}}\n").file("README.md", "old");
        build.runReusingCache("generateReadme");
        assertEquals("# consumer 2 by team-a\n", build.read("build/readme/README.md"));
        assertEquals("old", build.read("README.md"));
        build.run("updateReadme");
        assertEquals("# consumer 2 by team-a\n", build.read("README.md"));
    }

    @Test
    void namesUnknownPlaceholder() {
        TestBuild build = TestBuild.in(dir).apply("readme-generator", "").file("README.template.md", "{{nope}}");
        assertTrue(build.fail("generateReadme").getOutput().contains("No value for placeholders: nope"));
    }
}
