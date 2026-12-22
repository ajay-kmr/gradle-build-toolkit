package dev.gradle.toolkit.project.propertiesvalidator;

import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.MapProperty;

/**
 * Configures rules that every source file must meet.
 */
public abstract class PropertiesValidatorExtension {
    /**
     * The files to check.
     */
    public abstract ConfigurableFileCollection getSources();

    /**
     * Keys that must have a value.
     */
    public abstract ListProperty<String> getRequiredKeys();

    /**
     * Regular expressions that whole values must match, by key. Absent keys are not checked.
     */
    public abstract MapProperty<String, String> getValuePatterns();
}
