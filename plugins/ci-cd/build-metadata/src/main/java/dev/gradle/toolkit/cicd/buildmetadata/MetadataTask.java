package dev.gradle.toolkit.cicd.buildmetadata;

import dev.gradle.toolkit.fileutils.TextFiles;
import dev.gradle.toolkit.jsonutils.Json;
import dev.gradle.toolkit.metadatautils.ProjectCoordinates;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

import java.io.IOException;
import java.util.Map;
import java.util.TreeMap;

/**
 * Writes the project's coordinates, the details a subclass adds, and free attributes as JSON.
 */
@DisableCachingByDefault(because = "Writing a small file is faster than loading it from the cache")
public abstract class MetadataTask extends DefaultTask {
    /**
     * The group.
     */
    @Input
    public abstract Property<String> getProjectGroup();

    /**
     * The name.
     */
    @Input
    public abstract Property<String> getProjectName();

    /**
     * The version.
     */
    @Input
    public abstract Property<String> getProjectVersion();

    /**
     * Additional entries.
     */
    @Input
    public abstract MapProperty<String, String> getAttributes();

    /**
     * The file to write.
     */
    @OutputFile
    public abstract RegularFileProperty getOutputFile();

    /**
     * Adds the details of this kind of metadata, in the order they should appear.
     */
    protected abstract void describe(Map<String, Object> values);

    /**
     * Writes the file.
     */
    @TaskAction
    public void write() throws IOException {
        Map<String, Object> values = new ProjectCoordinates(
                getProjectGroup().get(), getProjectName().get(), getProjectVersion().get()).toMap();
        describe(values);
        values.put("attributes", new TreeMap<>(getAttributes().get()));
        TextFiles.write(getOutputFile().get().getAsFile().toPath(), Json.format(values));
    }
}
