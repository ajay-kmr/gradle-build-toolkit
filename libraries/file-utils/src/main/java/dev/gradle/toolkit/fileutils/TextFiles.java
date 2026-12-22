package dev.gradle.toolkit.fileutils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * UTF-8 text files.
 */
public final class TextFiles {
    private TextFiles() {
    }

    /**
     * Writes text, creating parent directories and replacing existing content.
     */
    public static void write(Path file, String text) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        Files.createDirectories(parent);
        Files.writeString(file, text);
    }
}
