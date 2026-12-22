package dev.gradle.toolkit.processutils;

import java.io.IOException;

/**
 * Thrown when a process cannot start, times out or ends with an exit code that is not allowed.
 */
public final class ProcessFailedException extends IOException {
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     */
    public ProcessFailedException(String message, Throwable cause) {
        super(message, cause);
    }
}
