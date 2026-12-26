package dev.gradle.toolkit.build.openapigeneration;

import org.gradle.api.Named;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.provider.Property;

/**
 * A server or client to generate from one OpenAPI document.
 */
public abstract class OpenapiCode implements Named {
    /**
     * The OpenAPI document, as YAML or JSON.
     */
    public abstract RegularFileProperty getDocument();

    /**
     * The Java package that gets the packages {@code api}, {@code model} and {@code config}.
     */
    public abstract Property<String> getBasePackage();

    /**
     * More options of the {@code spring} generator of OpenAPI Generator. They replace the plugin's own choices.
     */
    public abstract MapProperty<String, String> getOptions();
}
