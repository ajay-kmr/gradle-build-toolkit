package dev.gradle.toolkit.documentation.readmegenerator;

import dev.gradle.toolkit.fileutils.TextFiles;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

import java.io.IOException;
import java.nio.file.Files;

/**
 * Replaces the project's README.
 */
@DisableCachingByDefault(because = "It changes a source file")
public abstract class UpdateReadme extends DefaultTask {
    /**
     * The generated README.
     */
    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    public abstract RegularFileProperty getSource();

    /**
     * The project's README.
     */
    @OutputFile
    public abstract RegularFileProperty getReadme();

    /**
     * Replaces the README.
     */
    @TaskAction
    public void update() throws IOException {
        TextFiles.write(getReadme().get().getAsFile().toPath(), Files.readString(getSource().get().getAsFile().toPath()));
    }
}
