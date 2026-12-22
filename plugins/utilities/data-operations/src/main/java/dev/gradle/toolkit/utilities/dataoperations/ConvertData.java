package dev.gradle.toolkit.utilities.dataoperations;

import dev.gradle.toolkit.fileutils.TextFiles;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Converts between JSON and YAML, or formats a file consistently if both have the same format.
 */
@DisableCachingByDefault(because = "Converting is faster than loading from the cache")
public abstract class ConvertData extends DefaultTask {
    /**
     * The file to read. Its extension says which format it has.
     */
    @InputFile
    @PathSensitive(PathSensitivity.NAME_ONLY)
    public abstract RegularFileProperty getSource();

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
     * Converts the file.
     */
    @TaskAction
    public void convert() throws IOException {
        Path source = getSource().get().getAsFile().toPath();
        Path output = getOutputFile().get().getAsFile().toPath();
        TextFiles.write(output, DataFormat.of(output)
                .format(DataFormat.parseAll(List.of(source), getAllowBooleanWords().get()).get(0)));
    }
}
