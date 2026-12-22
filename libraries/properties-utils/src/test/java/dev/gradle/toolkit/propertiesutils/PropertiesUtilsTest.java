package dev.gradle.toolkit.propertiesutils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PropertiesUtilsTest {
    @TempDir
    Path dir;

    @Test
    void formatsSortedAndRoundTrips() throws IOException {
        Map<String, String> values = Map.of("b", "x = y", "a", "line\nbreak", "#c", "é");
        String text = PropertyFiles.format(values);
        assertEquals(text, PropertyFiles.format(values));
        assertEquals(values, PropertyFiles.load(Files.writeString(dir.resolve("p"), text)));
    }

    @Test
    void loadsEmptyFileAndNamesMalformedOne() throws IOException {
        assertTrue(PropertyFiles.load(Files.writeString(dir.resolve("empty"), "")).isEmpty());
        Path bad = Files.writeString(dir.resolve("bad"), "a=\\uZZZZ");
        assertTrue(assertThrows(IOException.class, () -> PropertyFiles.load(bad)).getMessage().contains("bad"));
    }

    @Test
    void selectsByPattern() {
        Map<String, String> values = Map.of("app.name", "1", "app.x", "2", "db.url", "3");
        assertEquals(Map.of("app.name", "1"), PropertySelector.select(values, List.of("app.*"), List.of("*.x")));
        assertEquals(values, PropertySelector.select(values, List.of(), List.of()));
    }

    @Test
    void masksSensitiveKeys() {
        var masked = PropertySelector.mask(Map.of("db.PASSWORD", "p", "url", "u"), PropertySelector.SENSITIVE_KEYS);
        assertEquals(Map.of("db.PASSWORD", PropertySelector.MASK, "url", "u"), masked);
    }
}
