package dev.gradle.toolkit.utilities.archiveoperations;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArchiveOperationsPluginTest {
    @TempDir
    Path dir;

    @Test
    void createsAndExtracts() {
        TestBuild build = TestBuild.in(dir).file("in/a/x.txt", "x").apply("archive-operations", """
                def pack = tasks.register('pack', CreateArchive) {
                    sourceDirectory = file('in')
                    archiveFile = layout.buildDirectory.file('x.tar.gz')
                }
                tasks.register('unpack', ExtractArchive) {
                    archiveFile = pack.flatMap { it.archiveFile }
                    outputDirectory = layout.buildDirectory.dir('out')
                }
                """);
        build.runReusingCache("unpack");
        assertEquals("x", build.read("build/out/a/x.txt"));
    }

    @Test
    void rejectsZipSlip() throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(dir.resolve("evil.zip")))) {
            zip.putNextEntry(new ZipEntry("../../evil.txt"));
            zip.write(1);
        }
        TestBuild build = TestBuild.in(dir).apply("archive-operations", """
                tasks.register('unpack', ExtractArchive) {
                    archiveFile = file('evil.zip')
                    outputDirectory = layout.buildDirectory.dir('out')
                }
                """);
        assertTrue(build.fail("unpack").getOutput().contains("outside the destination"));
        assertFalse(Files.exists(dir.resolve("evil.txt")));
    }
}
