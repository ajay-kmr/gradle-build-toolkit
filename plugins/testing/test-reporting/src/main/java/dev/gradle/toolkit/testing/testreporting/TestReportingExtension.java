package dev.gradle.toolkit.testing.testreporting;

import org.gradle.api.file.RegularFileProperty;

/**
 * Configures the test summary.
 */
public abstract class TestReportingExtension {
    /**
     * The file to write.
     */
    public abstract RegularFileProperty getOutputFile();
}
