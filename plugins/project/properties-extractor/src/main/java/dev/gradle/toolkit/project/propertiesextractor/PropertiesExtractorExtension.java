package dev.gradle.toolkit.project.propertiesextractor;

import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;

/**
 * Configures which properties are extracted. Patterns ignore case, and {@code *} matches any characters.
 */
public abstract class PropertiesExtractorExtension {
    /**
     * The properties files to read. Later files win.
     */
    public abstract ConfigurableFileCollection getSources();

    /**
     * Patterns of keys to include. All keys are included if there are none.
     */
    public abstract ListProperty<String> getIncludes();

    /**
     * Patterns of keys to exclude.
     */
    public abstract ListProperty<String> getExcludes();

    /**
     * Patterns of keys whose values are masked.
     */
    public abstract ListProperty<String> getSensitiveKeys();

    /**
     * The output format.
     */
    public abstract Property<OutputFormat> getFormat();

    /**
     * The file to write.
     */
    public abstract RegularFileProperty getOutputFile();
}
