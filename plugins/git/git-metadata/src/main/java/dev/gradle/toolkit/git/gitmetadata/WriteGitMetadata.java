package dev.gradle.toolkit.git.gitmetadata;

import dev.gradle.toolkit.fileutils.TextFiles;
import dev.gradle.toolkit.propertiesutils.PropertyFiles;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

import java.io.IOException;

/**
 * Writes Git metadata to a properties file.
 */
@DisableCachingByDefault(because = "Writing a small file is faster than loading it from the cache")
public abstract class WriteGitMetadata extends DefaultTask {
    /**
     * The entries to write.
     */
    @Input
    public abstract MapProperty<String, String> getMetadata();

    /**
     * The file to write.
     */
    @OutputFile
    public abstract RegularFileProperty getOutputFile();

    /**
     * Writes the file.
     */
    @TaskAction
    public void write() throws IOException {
        TextFiles.write(getOutputFile().get().getAsFile().toPath(), PropertyFiles.format(getMetadata().get()));
    }
}
