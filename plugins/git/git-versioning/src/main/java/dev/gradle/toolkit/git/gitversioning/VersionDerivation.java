package dev.gradle.toolkit.git.gitversioning;

import dev.gradle.toolkit.versionutils.SemanticVersion;

/**
 * The rule that turns repository state into a version.
 */
final class VersionDerivation {
    private VersionDerivation() {
    }

    /**
     * Returns the tagged version for a clean tagged commit, and otherwise a pre-release of the next one.
     *
     * @param base   the nearest tagged version, or the initial version
     * @param tagged whether {@code base} comes from a tag
     */
    static String derive(SemanticVersion base, boolean tagged, int distance, String shortCommit, boolean dirty) {
        if (tagged && distance == 0 && !dirty) {
            return base.toString();
        }
        SemanticVersion next = tagged ? base.nextPatch() : base.with("", "");
        // After a pre-release tag, continue from it: 1.0.0-rc.1 is followed by 1.0.0-rc.1.dev.2.
        String preRelease = tagged && base.isPreRelease() ? base.preRelease() + ".dev." + distance : "dev." + distance;
        return next.with(preRelease, shortCommit + (dirty ? ".dirty" : "")).toString();
    }
}
