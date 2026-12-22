package dev.gradle.toolkit.quality.documentationcheck;

import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.provider.ListProperty;

/**
 * Configures documentation checks.
 */
public abstract class DocumentationCheckExtension {
    /**
     * Paths, relative to the project, of documents that must exist.
     */
    public abstract ListProperty<String> getRequiredDocuments();

    /**
     * Markdown files whose links are checked.
     */
    public abstract ConfigurableFileCollection getDocuments();
}
