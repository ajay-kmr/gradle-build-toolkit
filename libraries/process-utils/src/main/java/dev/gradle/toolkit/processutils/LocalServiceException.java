package dev.gradle.toolkit.processutils;

/** Why a service cannot be started or stopped, in words for the person who asked for it. */
public final class LocalServiceException extends Exception {
    private static final long serialVersionUID = 1L;

    /** Creates an exception with this message. */
    public LocalServiceException(String message) {
        super(message);
    }
}
