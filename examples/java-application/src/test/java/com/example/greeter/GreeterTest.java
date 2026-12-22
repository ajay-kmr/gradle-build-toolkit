package com.example.greeter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class GreeterTest {
    @Test
    void greetsByName() {
        assertEquals("Hello, Ada and Alan!", Greeter.greet("Ada", "Alan"));
        assertEquals("Hello!", Greeter.greet());
    }
}
