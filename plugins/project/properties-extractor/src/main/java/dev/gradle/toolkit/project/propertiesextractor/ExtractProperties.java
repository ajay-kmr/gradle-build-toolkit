package dev.gradle.toolkit.project.propertiesextractor;

import dev.gradle.toolkit.fileutils.TextFiles;
import dev.gradle.toolkit.jsonutils.Json;
import dev.gradle.toolkit.propertiesutils.PropertyFiles;
import dev.gradle.toolkit.propertiesutils.PropertySelector;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Extracts properties and masks sensitive values.
 */
@DisableCachingByDefault(because = "Writing a small file is faster than loading it from the cache")
public abstract class ExtractProperties extends DefaultTask {
    /**
     * The files to read, in order.
     */
    @InputFiles
    @PathSensitive(PathSensitivity.NAME_ONLY)
    public abstract ConfigurableFileCollection getSources();

    /**
     * Returns the file names in order, because Gradle ignores the order of input files.
     */
    @Input
    public List<String> getSourceOrder() {
        return getSources().getFiles().stream().map(File::getName).toList();
    }

    /**
     * Patterns of keys to include.
     */
    @Input
    public abstract ListProperty<String> getIncludes();

    /**
     * Patterns of keys to exclude.
     */
    @Input
    public abstract ListProperty<String> getExcludes();

    /**
     * Patterns of keys whose values are masked.
     */
    @Input
    public abstract ListProperty<String> getSensitiveKeys();

    /**
     * The output format.
     */
    @Input
    public abstract Property<OutputFormat> getFormat();

    /**
     * The file to write.
     */
    @OutputFile
    public abstract RegularFileProperty getOutputFile();

    /**
     * Writes the selected properties.
     */
    @TaskAction
    public void extract() throws IOException {
        Map<String, String> all = new TreeMap<>();
        for (File file : getSources()) {
            all.putAll(PropertyFiles.load(file.toPath()));
        }
        Map<String, String> selected = PropertySelector.mask(
                PropertySelector.select(all, getIncludes().get(), getExcludes().get()), getSensitiveKeys().get());
        TextFiles.write(getOutputFile().get().getAsFile().toPath(),
                getFormat().get() == OutputFormat.JSON ? Json.format(selected) : PropertyFiles.format(selected));
    }
}
