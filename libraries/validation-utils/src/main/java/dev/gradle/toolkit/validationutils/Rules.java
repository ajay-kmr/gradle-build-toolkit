package dev.gradle.toolkit.validationutils;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Reusable validation rules. Each returns every violation rather than stopping at the first.
 */
public final class Rules {
    private Rules() {
    }

    /**
     * Requires the whole value to match a regular expression.
     */
    public static ValidationResult matches(String source, String value, String regex, String remedy) {
        return Pattern.matches(regex, value) ? ValidationResult.valid()
                : new ValidationResult(List.of(
                new Violation(source, "'" + value + "' does not match '" + regex + "'.", remedy)));
    }

    /**
     * Requires each key to be present with a non-blank value.
     */
    public static ValidationResult requiredKeys(String source, Map<String, String> values, Collection<String> keys) {
        return new ValidationResult(keys.stream()
                .filter(key -> values.get(key) == null || values.get(key).isBlank())
                .map(key -> new Violation(source, "required key '" + key + "' is missing or blank.",
                        "Add a value for '" + key + "'."))
                .toList());
    }
}
