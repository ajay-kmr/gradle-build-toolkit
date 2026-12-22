package dev.gradle.toolkit.publishing.artifactpublishing;

import org.gradle.api.Named;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;

import javax.inject.Inject;

/**
 * An extra file to publish.
 */
public abstract class PublishedFile implements Named {
    private final String name;

    /**
     * Called by Gradle.
     */
    @Inject
    public PublishedFile(String name) {
        this.name = name;
    }

    @Override
    public String getName() {
        return name;
    }

    /**
     * The file. If a task creates it, that task runs first.
     */
    public abstract RegularFileProperty getFile();

    /**
     * The Maven classifier; the entry's name by default.
     */
    public abstract Property<String> getClassifier();

    /**
     * The Maven extension; that of the file by default.
     */
    public abstract Property<String> getExtension();
}
