package dev.gradle.toolkit.gitutils;

import java.nio.file.Path;

/**
 * Thrown when a path is not inside a Git repository.
 */
public final class NotARepositoryException extends GitException {
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception for a path.
     */
    public NotARepositoryException(Path path) {
        super("Not a Git repository (or any parent directory): " + path, null);
    }
}
