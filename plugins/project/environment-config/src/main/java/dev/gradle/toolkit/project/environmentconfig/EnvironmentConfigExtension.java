package dev.gradle.toolkit.project.environmentconfig;

import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;

/**
 * Configures environment selection.
 */
public abstract class EnvironmentConfigExtension {
    /**
     * The environment, by default from {@code -Penvironment}.
     */
    public abstract Property<String> getEnvironment();

    /**
     * The directory with the configuration files.
     */
    public abstract DirectoryProperty getConfigDirectory();

    /**
     * The base file name without extension.
     */
    public abstract Property<String> getBaseName();

    /**
     * Whether to accept an unquoted yes, no, on or off as a YAML value. By default, it is an error.
     */
    public abstract Property<Boolean> getAllowBooleanWords();

    /**
     * The directory to write the merged file to.
     */
    public abstract DirectoryProperty getOutputDirectory();
}
