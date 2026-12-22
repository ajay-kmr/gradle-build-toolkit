package dev.gradle.toolkit.jsonutils;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonTest {
    @Test
    void roundTripsAndKeepsOrder() throws IOException {
        String text = "{\n  \"b\" : 1.10,\n  \"a\" : [\n    true,\n    null\n  ]\n}\n";
        assertEquals(text, Json.format(Json.parse(text, "t")));
    }

    @Test
    void reportsLineAndColumn() {
        var e = assertThrows(JsonParseException.class, () -> Json.parse("{\n  \"a\": x\n}", "f.json"));
        assertEquals(2, e.getLine());
        assertTrue(e.getColumn() > 1);
        assertTrue(e.getMessage().contains("f.json"));
    }

    @Test
    void rejectsEmptyDuplicateAndTrailing() {
        for (String text : List.of("", "{\"a\":1,\"a\":2}", "{} {}")) {
            assertThrows(JsonParseException.class, () -> Json.parse(text, "t"), text);
        }
    }

    @Test
    void rejectsValuesThatAreNotData() {
        assertThrows(IllegalArgumentException.class, () -> Json.format(new Object()));
    }

    @Test
    void mergesDeeply() {
        Object merged = DataMerge.merge(Map.of("a", Map.of("x", 1, "y", 2), "l", List.of(1)),
                Map.of("a", Map.of("y", 3), "l", List.of(2)));
        assertEquals(Map.of("a", Map.of("x", 1, "y", 3), "l", List.of(2)), merged);
    }
}
