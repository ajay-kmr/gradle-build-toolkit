package dev.gradle.toolkit.security.sbomgeneration;

import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;

/**
 * Configures the bill of materials.
 */
public abstract class SbomGenerationExtension {
    /**
     * The names of the configurations to include.
     */
    public abstract ListProperty<String> getConfigurations();

    /**
     * The file to write.
     */
    public abstract RegularFileProperty getOutputFile();
}
