package dev.gradle.toolkit.versionutils;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SemanticVersionTest {
    @Test
    void followsSemVerPrecedence() {
        // The example order from semver.org, section 11.
        List<String> order = List.of("1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta", "1.0.0-beta.2",
                "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0", "1.0.1", "1.2.0", "1.10.0", "2.0.0");
        for (int i = 1; i < order.size(); i++) {
            assertTrue(SemanticVersion.parse(order.get(i - 1)).compareTo(SemanticVersion.parse(order.get(i))) < 0,
                    order.get(i - 1) + " < " + order.get(i));
        }
        assertEquals(0, SemanticVersion.parse("1.0.0+a").compareTo(SemanticVersion.parse("1.0.0+b")));
    }

    @Test
    void rejectsInvalid() {
        for (String text : List.of("", "1", "1.2", "01.2.3", "1.2.3-", "1.2.3-01", "v1.2.3", "1.2.3+")) {
            assertTrue(SemanticVersion.tryParse(text).isEmpty(), text);
        }
        assertThrows(IllegalArgumentException.class, () -> SemanticVersion.parse("x"));
    }

    @Test
    void derivesNextVersions() {
        assertEquals("1.2.4", SemanticVersion.parse("1.2.3").nextPatch().toString());
        assertEquals("1.2.3", SemanticVersion.parse("1.2.3-rc.1").nextPatch().toString());
        assertEquals("1.2.3-dev.4+abc", SemanticVersion.parse("1.2.3").with("dev.4", "abc").toString());
    }
}
