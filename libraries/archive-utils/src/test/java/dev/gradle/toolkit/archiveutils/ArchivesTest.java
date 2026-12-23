package dev.gradle.toolkit.archiveutils;

import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream;
import org.apache.commons.compress.archivers.tar.TarConstants;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArchivesTest {
    @TempDir
    Path dir;

    private Path source() throws IOException {
        Files.createDirectories(dir.resolve("src/d"));
        Files.writeString(dir.resolve("src/d/b.txt"), "b");
        Files.writeString(dir.resolve("src/a.txt"), "a");
        return dir.resolve("src");
    }

    @ParameterizedTest
    @ValueSource(strings = {"x.zip", "x.tar.gz"})
    void roundTripsReproducibly(String name) throws IOException {
        Path first = dir.resolve("1/" + name);
        Path second = dir.resolve("2/" + name);
        Archives.create(source(), first);
        Archives.create(source(), second);
        assertArrayEquals(Files.readAllBytes(first), Files.readAllBytes(second));
        assertEquals(List.of("a.txt", "d/b.txt"), Archives.list(first));
        Archives.extract(first, dir.resolve("out"), ArchiveLimits.DEFAULT);
        assertEquals("b", Files.readString(dir.resolve("out/d/b.txt")));
    }

    @Test
    void readsTarOfSeveralGzipMembers() throws IOException {
        Path archive = dir.resolve("x.tar.gz");
        Archives.create(source(), archive);
        byte[] tar;
        try (InputStream in = new GZIPInputStream(Files.newInputStream(archive))) {
            tar = in.readAllBytes();
        }
        // Some tools, such as bgzip, write a file as several members, one after the other.
        try (OutputStream file = Files.newOutputStream(archive)) {
            for (int start = 0; start < tar.length; start += 700) {
                GZIPOutputStream member = new GZIPOutputStream(file);
                member.write(tar, start, Math.min(700, tar.length - start));
                member.finish();
            }
        }
        assertEquals(List.of("a.txt", "d/b.txt"), Archives.list(archive));
        Archives.extract(archive, dir.resolve("out"), ArchiveLimits.DEFAULT);
        assertEquals("b", Files.readString(dir.resolve("out/d/b.txt")));
    }

    @Test
    void rejectsZipSlipBeforeWritingAnything() throws IOException {
        Path archive = dir.resolve("evil.zip");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(archive))) {
            for (String name : List.of("good.txt", "../evil.txt")) {
                zip.putNextEntry(new ZipEntry(name));
                zip.write(1);
            }
        }
        var e = assertThrows(ArchiveException.class,
                () -> Archives.extract(archive, dir.resolve("out"), ArchiveLimits.DEFAULT));
        assertTrue(e.getMessage().contains("../evil.txt"));
        assertFalse(Files.exists(dir.resolve("evil.txt")) || Files.exists(dir.resolve("out")));
    }

    @Test
    void rejectsLinks() throws IOException {
        Path archive = dir.resolve("link.tar.gz");
        try (OutputStream out = new GZIPOutputStream(Files.newOutputStream(archive));
             TarArchiveOutputStream tar = new TarArchiveOutputStream(out)) {
            TarArchiveEntry entry = new TarArchiveEntry("link", TarConstants.LF_SYMLINK);
            entry.setLinkName("/etc");
            tar.putArchiveEntry(entry);
            tar.closeArchiveEntry();
        }
        assertThrows(ArchiveException.class, () -> Archives.extract(archive, dir.resolve("out"), ArchiveLimits.DEFAULT));
    }

    @Test
    void enforcesLimits() throws IOException {
        Path archive = dir.resolve("x.zip");
        Archives.create(source(), archive);
        for (ArchiveLimits limits : List.of(new ArchiveLimits(1, 100), new ArchiveLimits(10, 1))) {
            var e = assertThrows(ArchiveException.class, () -> Archives.extract(archive, dir.resolve("o"), limits));
            assertTrue(e.getMessage().contains("limit of 1 "));
        }
    }

    @Test
    void handlesEmptyDirectoryAndUnknownFormat() throws IOException {
        Archives.create(Files.createDirectory(dir.resolve("none")), dir.resolve("empty.zip"));
        assertEquals(List.of(), Archives.list(dir.resolve("empty.zip")));
        assertThrows(IllegalArgumentException.class, () -> Archives.list(dir.resolve("a.rar")));
    }
}
