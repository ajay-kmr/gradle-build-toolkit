package dev.gradle.toolkit.yamlutils;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class YamlTest {
    @Test
    void roundTrips() throws IOException {
        Object value = Map.of("a", List.of(1, "01", true), "b", Map.of("c", "x: y"));
        assertEquals(value, Yaml.parse(Yaml.format(value), "t"));
    }

    @Test
    void reportsLineAndColumn() {
        var e = assertThrows(YamlParseException.class, () -> Yaml.parse("a: 1\nb: [1, 2\nc: 3\n", "f.yaml"));
        assertTrue(e.getLine() >= 2);
        assertTrue(e.getMessage().contains("f.yaml"));
    }

    @Test
    void readsScalarsAsYaml12() throws IOException {
        assertEquals(List.of(true, true, false, 31, 8, 15, 1, 0.5, "08", "0189", "1:30"),
                Yaml.parse("[true, True, FALSE, 0x1F, 010, 0o17, +1, .5, 08, 0189, 1:30]", "t"));
        assertEquals(List.of("yes", "no", "on", "off"), Yaml.parse("[yes, no, on, off]", "t"));
        assertEquals(Arrays.asList(null, null, null), Yaml.parse("[~, null, NULL]", "t"));
    }

    @Test
    void writesTextThatLooksLikeAnotherTypeInQuotes() throws IOException {
        List<String> text = List.of("yes", "no", "on", "true", "null", "~", "0x1F", "0o17", "010", "08", ".NaN", "1e3", "1.5",
                "");
        assertEquals(text, Yaml.parse(Yaml.format(text), "t"));
        // Tools that read YAML 1.1 would take it for a boolean without the quotes.
        assertEquals("a: \"no\"\n", Yaml.format(Map.of("a", "no")));
    }

    @Test
    void rejectsDuplicateKeys() {
        assertThrows(YamlParseException.class, () -> Yaml.parse("a: 1\na: 2\n", "t"));
    }

    @Test
    void countsDocuments() throws IOException {
        assertEquals(2, Yaml.parseAll("a: 1\n---\nb: 2\n", "t").size());
        assertThrows(YamlParseException.class, () -> Yaml.parse("a: 1\n---\nb: 2\n", "t"));
        assertThrows(YamlParseException.class, () -> Yaml.parse("", "t"));
    }

    @Test
    void readsAListAsOneDocument() throws IOException {
        assertEquals(List.of("a"), Yaml.parse("- a\n", "t"));
        assertEquals(List.of(List.of(1, 2), Map.of("b", 3)), Yaml.parseAll("- 1\n- 2\n---\nb: 3\n", "t"));
    }

    @Test
    void findsBooleanWordsOnlyWhereTheyAreAmbiguous() {
        String text = "on: {push: no}\nyes:\n  - Off\n  - 'no'\n  - !!str no\n  - known\n"
                + "a: &x {k: [1]}\nb: *x\nc: ON # no\n---\nyes\n";
        assertEquals(List.of("1:12 no", "3:5 Off", "9:4 ON", "11:1 yes"), Yaml.findBooleanWords(text, "f").stream()
                .map(word -> word.line() + ":" + word.column() + " " + word.word()).toList());
        assertEquals(List.of(), Yaml.findBooleanWords("", "f"));
    }
}
