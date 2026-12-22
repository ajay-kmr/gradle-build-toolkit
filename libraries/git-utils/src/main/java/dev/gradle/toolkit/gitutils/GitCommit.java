package dev.gradle.toolkit.gitutils;

import java.io.Serializable;
import java.time.Instant;

/**
 * One commit.
 *
 * @param id      the full hash
 * @param message the full message
 * @param author  the author's name
 * @param time    the commit time
 */
public record GitCommit(String id, String message, String author, Instant time) implements Serializable {
    /**
     * Returns the first eight characters of the hash.
     */
    public String shortId() {
        return id.substring(0, 8);
    }

    /**
     * Returns the first line of the message.
     */
    public String subject() {
        return message.lines().findFirst().orElse("");
    }
}
