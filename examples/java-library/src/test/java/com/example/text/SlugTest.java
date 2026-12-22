package com.example.text;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SlugTest {
    @Test
    void joinsWords() {
        assertEquals("hello-world", Slug.of(" Hello, World! "));
    }
}
