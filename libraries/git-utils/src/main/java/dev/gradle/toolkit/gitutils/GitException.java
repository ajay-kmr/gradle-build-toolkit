package dev.gradle.toolkit.gitutils;

import java.io.IOException;

/**
 * Thrown when a repository cannot be read or changed.
 */
public class GitException extends IOException {
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     */
    public GitException(String message, Throwable cause) {
        super(message, cause);
    }
}
