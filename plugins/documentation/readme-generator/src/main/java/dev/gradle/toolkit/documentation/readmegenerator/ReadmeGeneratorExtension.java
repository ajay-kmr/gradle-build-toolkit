package dev.gradle.toolkit.documentation.readmegenerator;

import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.MapProperty;

/**
 * Configures README generation.
 */
public abstract class ReadmeGeneratorExtension {
    /**
     * The template, with placeholders such as <code>{{project.name}}</code>.
     */
    public abstract RegularFileProperty getTemplate();

    /**
     * Values by placeholder name.
     */
    public abstract MapProperty<String, String> getValues();
}
