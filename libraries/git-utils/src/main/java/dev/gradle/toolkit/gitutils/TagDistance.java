package dev.gradle.toolkit.gitutils;

import java.io.Serializable;

/**
 * The nearest tag reachable from HEAD.
 *
 * @param tag      the tag name
 * @param distance the number of commits since the tag
 */
public record TagDistance(String tag, int distance) implements Serializable {
}
