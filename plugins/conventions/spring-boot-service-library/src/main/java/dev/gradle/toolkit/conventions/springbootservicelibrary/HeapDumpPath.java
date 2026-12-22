package dev.gradle.toolkit.conventions.springbootservicelibrary;

import org.gradle.api.tasks.Internal;
import org.gradle.process.CommandLineArgumentProvider;

import java.util.List;

/**
 * Tells a test process where to write a heap dump. The path differs between machines, so it is no task input.
 */
final class HeapDumpPath implements CommandLineArgumentProvider {
    private final String directory;

    HeapDumpPath(String directory) {
        this.directory = directory;
    }

    @Internal
    String getDirectory() {
        return directory;
    }

    @Override
    public Iterable<String> asArguments() {
        return List.of("-XX:HeapDumpPath=" + directory);
    }
}
