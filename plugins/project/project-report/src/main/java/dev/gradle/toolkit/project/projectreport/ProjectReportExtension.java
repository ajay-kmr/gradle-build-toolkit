package dev.gradle.toolkit.project.projectreport;

import org.gradle.api.file.RegularFileProperty;

/**
 * Configures the project report.
 */
public abstract class ProjectReportExtension {
    /**
     * The file to write.
     */
    public abstract RegularFileProperty getOutputFile();
}
