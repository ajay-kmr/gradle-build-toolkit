package dev.gradle.toolkit.fileutils;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Thrown when a path would leave the directory it must stay in.
 */
public final class UnsafePathException extends IOException {
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception for a path and the root it leaves.
     */
    public UnsafePathException(String path, Path root) {
        super("Path '" + path + "' is outside the allowed directory " + root);
    }
}
