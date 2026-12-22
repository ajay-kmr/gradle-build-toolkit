package dev.gradle.toolkit.dependency.dependencyreport;

import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;

/**
 * Configures the dependency report.
 */
public abstract class DependencyReportExtension {
    /**
     * The names of the configurations to report.
     */
    public abstract ListProperty<String> getConfigurations();

    /**
     * The file to write.
     */
    public abstract RegularFileProperty getOutputFile();
}
