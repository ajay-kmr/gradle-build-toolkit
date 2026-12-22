package dev.gradle.toolkit.validationutils;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RulesTest {
    @Test
    void reportsEveryMissingKey() {
        ValidationResult result = Rules.requiredKeys("app.properties", Map.of("a", "1", "b", " "), List.of("a", "b", "c"));
        assertEquals(2, result.violations().size());
        assertTrue(result.describe("Invalid").contains("'c'"));
    }

    @Test
    void matchesWholeValue() {
        assertTrue(Rules.matches("branch", "feature/x", "feature/.+", "Rename it.").isValid());
        assertFalse(Rules.matches("branch", "my-feature/x", "feature/.+", "Rename it.").isValid());
    }

    @Test
    void combinesResults() {
        ValidationResult one = Rules.matches("a", "x", "y", "Fix.");
        assertEquals(2, one.and(one).violations().size());
        assertTrue(ValidationResult.valid().and(ValidationResult.valid()).isValid());
    }

    @Test
    void rejectsViolationWithoutRemedy() {
        assertThrows(NullPointerException.class, () -> new Violation("a", "b", null));
    }
}
