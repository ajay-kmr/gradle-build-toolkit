package dev.gradle.toolkit.conventions.cicdstandard;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class CiCdStandardPluginTest {
    @TempDir
    Path dir;

    @Test
    void worksOutsideCi() {
        TestBuild build = TestBuild.in(dir).apply("ci-cd-standard,core:java", "").gitRepository("x");
        assertTrue(build.runReusingCache("ciMetadata", "ciInfo").getOutput().contains("provider: LOCAL"));
        for (String file : new String[]{"git/git.properties", "metadata/build.json", "metadata/artifacts.json"}) {
            assertTrue(Files.exists(dir.resolve("build/" + file)), file);
        }
    }
}
