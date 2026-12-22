package dev.gradle.toolkit.versionutils;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A version following Semantic Versioning 2.0.0. Ordering ignores build metadata, while equality includes it.
 *
 * @param major      the major number
 * @param minor      the minor number
 * @param patch      the patch number
 * @param preRelease dot-separated pre-release identifiers, or an empty string
 * @param build      dot-separated build metadata, or an empty string
 */
public record SemanticVersion(long major, long minor, long patch, String preRelease, String build)
        implements Comparable<SemanticVersion> {
    private static final Pattern PATTERN = Pattern.compile("(0|[1-9]\\d{0,17})\\.(0|[1-9]\\d{0,17})\\.(0|[1-9]\\d{0,17})"
            + "(?:-((?:0|[1-9]\\d*|\\d*[A-Za-z-][0-9A-Za-z-]*)(?:\\.(?:0|[1-9]\\d*|\\d*[A-Za-z-][0-9A-Za-z-]*))*))?"
            + "(?:\\+([0-9A-Za-z-]+(?:\\.[0-9A-Za-z-]+)*))?");

    /**
     * Parses a version, or returns empty if the text is not one.
     */
    public static Optional<SemanticVersion> tryParse(String text) {
        Matcher m = PATTERN.matcher(text);
        if (!m.matches()) {
            return Optional.empty();
        }
        return Optional.of(new SemanticVersion(Long.parseLong(m.group(1)), Long.parseLong(m.group(2)),
                Long.parseLong(m.group(3)), m.group(4) == null ? "" : m.group(4), m.group(5) == null ? "" : m.group(5)));
    }

    /**
     * Parses a version.
     *
     * @throws IllegalArgumentException if the text is not a semantic version
     */
    public static SemanticVersion parse(String text) {
        return tryParse(text).orElseThrow(() -> new IllegalArgumentException(
                "'" + text + "' is not a semantic version. Expected for example 1.2.3 or 1.2.3-rc.1."));
    }

    /**
     * Returns whether this is a pre-release.
     */
    public boolean isPreRelease() {
        return !preRelease.isEmpty();
    }

    /**
     * Returns the release that follows: the same numbers for a pre-release, otherwise the next patch.
     */
    public SemanticVersion nextPatch() {
        return new SemanticVersion(major, minor, isPreRelease() ? patch : patch + 1, "", "");
    }

    /**
     * Returns this version with other pre-release identifiers and build metadata.
     */
    public SemanticVersion with(String newPreRelease, String newBuild) {
        return parse(major + "." + minor + "." + patch + (newPreRelease.isEmpty() ? "" : "-" + newPreRelease)
                + (newBuild.isEmpty() ? "" : "+" + newBuild));
    }

    @Override
    public int compareTo(SemanticVersion other) {
        int result = Long.compare(major, other.major);
        result = result != 0 ? result : Long.compare(minor, other.minor);
        result = result != 0 ? result : Long.compare(patch, other.patch);
        if (result != 0 || preRelease.equals(other.preRelease)) {
            return result;
        }
        if (preRelease.isEmpty() || other.preRelease.isEmpty()) {
            return preRelease.isEmpty() ? 1 : -1;
        }
        String[] left = preRelease.split("\\.");
        String[] right = other.preRelease.split("\\.");
        for (int i = 0; i < Math.min(left.length, right.length); i++) {
            int c = compareIdentifiers(left[i], right[i]);
            if (c != 0) {
                return c;
            }
        }
        return Integer.compare(left.length, right.length);
    }

    private static int compareIdentifiers(String left, String right) {
        boolean leftNumeric = left.chars().allMatch(Character::isDigit);
        boolean rightNumeric = right.chars().allMatch(Character::isDigit);
        if (leftNumeric && rightNumeric) {
            return left.length() != right.length() ? Integer.compare(left.length(), right.length()) : left.compareTo(right);
        }
        return leftNumeric == rightNumeric ? left.compareTo(right) : leftNumeric ? -1 : 1;
    }

    @Override
    public String toString() {
        return major + "." + minor + "." + patch + (preRelease.isEmpty() ? "" : "-" + preRelease)
                + (build.isEmpty() ? "" : "+" + build);
    }
}
