package dev.gradle.toolkit.fileutils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileUtilsTest {
    @TempDir
    Path dir;

    @Test
    void resolvesInsideRoot() throws IOException {
        assertEquals(dir.toAbsolutePath().resolve("a/b"), SafePaths.resolveInside(dir, "a/./b"));
    }

    @Test
    void rejectsTraversalAbsoluteAndRoot() {
        for (String path : new String[]{"../x", "a/../../x", "/etc/passwd", ".", ""}) {
            assertThrows(UnsafePathException.class, () -> SafePaths.resolveInside(dir, path), path);
        }
    }

    @Test
    void rejectsEscapeThroughSymbolicLink(@TempDir Path outside) throws IOException {
        Files.createSymbolicLink(dir.resolve("link"), outside);
        assertThrows(UnsafePathException.class, () -> SafePaths.resolveInside(dir, "link/new.txt"));
    }

    @Test
    void hashesKnownValue() throws IOException {
        Path file = Files.writeString(dir.resolve("f"), "abc");
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", Checksums.sha256(file));
        assertThrows(IllegalArgumentException.class, () -> Checksums.digest(file, "NOPE"));
    }

    @Test
    void replacesTokensLiterally() {
        assertEquals("v=$1 a@b", Tokens.replace("v=@x@ a@b", Map.of("x", "$1"), "@", "@"));
    }

    @Test
    void namesEveryUnknownToken() {
        var e = assertThrows(IllegalArgumentException.class,
                () -> Tokens.replace("{{b}} {{ a }}", Map.of(), "{{", "}}"));
        assertTrue(e.getMessage().endsWith("a, b"));
    }

    @Test
    void writesIntoNewDirectory() throws IOException {
        TextFiles.write(dir.resolve("x/y.txt"), "é");
        assertEquals("é", Files.readString(dir.resolve("x/y.txt")));
    }
}
