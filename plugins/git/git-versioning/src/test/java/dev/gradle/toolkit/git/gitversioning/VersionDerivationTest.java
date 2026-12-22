package dev.gradle.toolkit.git.gitversioning;

import dev.gradle.toolkit.versionutils.SemanticVersion;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VersionDerivationTest {
    private static String derive(String base, boolean tagged, int distance, boolean dirty) {
        return VersionDerivation.derive(SemanticVersion.parse(base), tagged, distance, "abc", dirty);
    }

    @Test
    void derivesVersions() {
        assertEquals("1.2.0", derive("1.2.0", true, 0, false));
        assertEquals("1.2.1-dev.3+abc", derive("1.2.0", true, 3, false));
        assertEquals("1.2.1-dev.0+abc.dirty", derive("1.2.0", true, 0, true));
        assertEquals("1.2.0-rc.1.dev.2+abc", derive("1.2.0-rc.1", true, 2, false));
        assertEquals("0.1.0-dev.4+abc", derive("0.1.0", false, 4, false));
    }
}
