package dev.gradle.toolkit.quality.documentationcheck;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MarkdownLinksTest {
    @Test
    void findsLocalLinksOutsideCode() {
        String text = """
                [a](a.md) and ![b](<b c.png> "t"), [web](https://x.y/z), [top](#top), [mail](mailto:a@b.c)
                `[code](no.md)`
                ```
                [fenced](no.md)
                ```
                [ref]: d.md#part
                """;
        assertEquals(List.of(new MarkdownLinks.Link(1, "a.md"), new MarkdownLinks.Link(1, "b c.png"),
                new MarkdownLinks.Link(6, "d.md#part")), MarkdownLinks.find(text));
    }
}
