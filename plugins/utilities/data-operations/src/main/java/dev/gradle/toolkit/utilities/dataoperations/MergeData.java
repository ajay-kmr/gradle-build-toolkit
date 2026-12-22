package dev.gradle.toolkit.utilities.dataoperations;

import dev.gradle.toolkit.fileutils.TextFiles;
import dev.gradle.toolkit.jsonutils.DataMerge;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.RegularFileProperty;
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
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Merges JSON and YAML files deeply. Later files win, and the formats can be mixed.
 */
@DisableCachingByDefault(because = "Merging is faster than loading from the cache")
public abstract class MergeData extends DefaultTask {
    /**
     * The files to merge, in order.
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
     * The file to write. Its extension selects the format.
     */
    @OutputFile
    public abstract RegularFileProperty getOutputFile();

    /**
     * Whether to accept an unquoted yes, no, on or off as a YAML value. By default, it is an error.
     */
    @Input
    public abstract Property<Boolean> getAllowBooleanWords();

    /**
     * Merges the files.
     */
    @TaskAction
    public void merge() throws IOException {
        Object result = Map.of();
        List<Path> files = getSources().getFiles().stream().map(File::toPath).toList();
        List<Object> values = DataFormat.parseAll(files, getAllowBooleanWords().get());
        for (int i = 0; i < files.size(); i++) {
            Object value = values.get(i);
            if (!(value instanceof Map)) {
                throw new GradleException(files.get(i) + " must contain an object or mapping to be merged.");
            }
            result = DataMerge.merge(result, value);
        }
        Path output = getOutputFile().get().getAsFile().toPath();
        TextFiles.write(output, DataFormat.of(output).format(result));
    }
}
