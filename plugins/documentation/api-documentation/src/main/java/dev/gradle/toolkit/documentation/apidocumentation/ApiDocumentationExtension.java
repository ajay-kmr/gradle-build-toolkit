package dev.gradle.toolkit.documentation.apidocumentation;

import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;

/**
 * Configures API documentation.
 */
public abstract class ApiDocumentationExtension {
    /**
     * The title.
     */
    public abstract Property<String> getTitle();

    /**
     * Base URLs of Javadoc to link to.
     */
    public abstract ListProperty<String> getLinks();

    /**
     * Whether Javadoc warnings fail the build.
     */
    public abstract Property<Boolean> getFailOnWarning();
}
