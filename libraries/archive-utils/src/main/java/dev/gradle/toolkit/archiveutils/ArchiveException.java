package dev.gradle.toolkit.archiveutils;

import java.io.IOException;
import java.io.Serial;

/**
 * Thrown when an archive is unsafe or exceeds its limits.
 */
public final class ArchiveException extends IOException {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     */
    public ArchiveException(String message) {
        super(message);
    }
}
