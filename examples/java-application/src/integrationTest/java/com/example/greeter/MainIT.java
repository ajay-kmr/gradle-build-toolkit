package com.example.greeter;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import org.junit.jupiter.api.Test;

class MainIT {
    @Test
    void runs() {
        assertDoesNotThrow(() -> Main.main(new String[]{"Ada"}));
    }
}
