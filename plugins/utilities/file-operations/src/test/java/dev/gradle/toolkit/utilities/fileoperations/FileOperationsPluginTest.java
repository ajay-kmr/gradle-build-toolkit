package dev.gradle.toolkit.utilities.fileoperations;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.gradle.testkit.runner.TaskOutcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileOperationsPluginTest {
    @TempDir
    Path dir;

    @Test
    void copiesReplacesAndHashes() {
        TestBuild build = TestBuild.in(dir).file("in/a/x.txt", "v=@version@").file("in/y.txt", "y")
                .apply("file-operations", """
                        tasks.register('replace', ReplaceTokens) {
                            sources.from('in')
                            renames = ['y.txt': 'z/y2.txt']
                            tokens = [version: '1.0']
                            outputDirectory = layout.buildDirectory.dir('replaced')
                        }
                        tasks.register('sums', ChecksumFiles) {
                            sources.from(tasks.named('replace'))
                            outputDirectory = layout.buildDirectory.dir('sums')
                        }
                        """);
        assertEquals(TaskOutcome.UP_TO_DATE, build.runReusingCache("sums").task(":replace").getOutcome());
        assertEquals("v=1.0", build.read("build/replaced/a/x.txt"));
        assertEquals("y", build.read("build/replaced/z/y2.txt"));
        String sums = build.read("build/sums/SHA256SUMS");
        assertTrue(sums.contains("a1fce4363854ff888cff4b8e7875d600c2682390412a8cf79b37d0b11148b0fa  y2.txt"), sums);
    }

    @Test
    void rejectsDestinationOutsideBeforeWriting() {
        TestBuild build = TestBuild.in(dir).file("in/a.txt", "a").file("in/b.txt", "b").apply("file-operations", """
                tasks.register('copyAll', CopyInto) {
                    sources.from('in')
                    renames = ['b.txt': '../../escaped.txt']
                    outputDirectory = layout.buildDirectory.dir('out')
                }
                """);
        assertTrue(build.fail("copyAll").getOutput().contains("outside the allowed directory"));
        assertFalse(Files.exists(dir.resolve("escaped.txt")) || Files.exists(dir.resolve("build/out/a.txt")));
    }
}
