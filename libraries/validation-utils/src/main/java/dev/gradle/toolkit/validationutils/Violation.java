package dev.gradle.toolkit.validationutils;

import java.util.Objects;

/**
 * One problem found by a validation.
 *
 * @param source  what was checked, such as a file or property name
 * @param message what is wrong
 * @param remedy  how to correct it
 */
public record Violation(String source, String message, String remedy) {
    /**
     * Rejects missing parts, so every violation can be acted on.
     */
    public Violation {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(remedy, "remedy");
    }

    @Override
    public String toString() {
        return source + ": " + message + " " + remedy;
    }
}
