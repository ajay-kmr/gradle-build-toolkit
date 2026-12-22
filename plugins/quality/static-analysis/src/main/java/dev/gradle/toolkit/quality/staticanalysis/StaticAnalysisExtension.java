package dev.gradle.toolkit.quality.staticanalysis;

import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;

/**
 * Configures SpotBugs.
 */
public abstract class StaticAnalysisExtension {
    /**
     * How thoroughly to analyze: min, less, default, more or max.
     */
    public abstract Property<String> getEffort();

    /**
     * The least confidence to report: low, medium or high.
     */
    public abstract Property<String> getReportLevel();

    /**
     * A SpotBugs filter of bugs to ignore.
     */
    public abstract RegularFileProperty getExcludeFilter();

    /**
     * The SpotBugs version.
     */
    public abstract Property<String> getSpotbugsVersion();
}
