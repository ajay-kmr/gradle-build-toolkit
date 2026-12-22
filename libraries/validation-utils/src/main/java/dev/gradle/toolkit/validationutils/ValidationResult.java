package dev.gradle.toolkit.validationutils;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * The outcome of a validation: every violation found, in order.
 *
 * @param violations the violations; empty when valid
 */
public record ValidationResult(List<Violation> violations) {
    /**
     * Copies the list, so the result is immutable.
     */
    public ValidationResult {
        violations = List.copyOf(violations);
    }

    /**
     * Returns a result without violations.
     */
    public static ValidationResult valid() {
        return new ValidationResult(List.of());
    }

    /**
     * Returns whether there are no violations.
     */
    public boolean isValid() {
        return violations.isEmpty();
    }

    /**
     * Returns a result with the violations of both.
     */
    public ValidationResult and(ValidationResult other) {
        List<Violation> all = new ArrayList<>(violations);
        all.addAll(other.violations);
        return new ValidationResult(all);
    }

    /**
     * Describes all violations, one per line, under a title.
     */
    public String describe(String title) {
        return title + violations.stream().map(v -> "\n  - " + v).collect(Collectors.joining());
    }
}
