package dev.gradle.toolkit.metadatautils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MetadataTest {
    @TempDir
    Path dir;

    @Test
    void describesFilesInOrder() throws IOException {
        Path b = Files.writeString(dir.resolve("b.jar"), "abc");
        Path a = Files.writeString(dir.resolve("a.jar"), "");
        List<ArtifactRecord> records = ArtifactRecord.ofAll(List.of(b, dir.resolve("missing"), a));
        assertEquals(List.of("a.jar", "b.jar"), records.stream().map(ArtifactRecord::name).toList());
        assertEquals(3, records.get(1).size());
        assertEquals("[name, size, sha256]", records.get(0).toMap().keySet().toString());
        assertEquals(List.of(), ArtifactRecord.ofAll(List.of()));
    }

    @Test
    void failsForMissingFile() {
        assertThrows(NoSuchFileException.class, () -> ArtifactRecord.of(dir.resolve("missing")));
    }

    @Test
    void ordersCoordinates() {
        assertEquals("{group=g, name=n, version=1}", new ProjectCoordinates("g", "n", "1").toMap().toString());
    }
}
