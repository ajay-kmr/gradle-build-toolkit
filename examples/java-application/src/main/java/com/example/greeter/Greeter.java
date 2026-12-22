package com.example.greeter;

/**
 * Creates greetings.
 */
final class Greeter {
    private Greeter() {
    }

    static String greet(String... names) {
        if (names.length == 0) {
            return "Hello!";
        }
        return "Hello, " + String.join(" and ", names) + "!";
    }
}
