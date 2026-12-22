package dev.gradle.toolkit.gitutils;

import java.io.Serializable;

/**
 * One tag.
 *
 * @param name     the name without {@code refs/tags/}
 * @param commitId the full hash of the tagged commit
 */
public record GitTag(String name, String commitId) implements Serializable {
}
