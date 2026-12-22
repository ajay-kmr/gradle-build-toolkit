package dev.gradle.toolkit.documentation.readmegenerator;

import dev.gradle.toolkit.fileutils.TextFiles;
import dev.gradle.toolkit.fileutils.Tokens;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Fills a README template.
 */
@DisableCachingByDefault(because = "Writing a small file is faster than loading it from the cache")
public abstract class GenerateReadme extends DefaultTask {
    /**
     * The template.
     */
    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    public abstract RegularFileProperty getTemplate();

    /**
     * Values by placeholder name.
     */
    @Input
    public abstract MapProperty<String, String> getValues();

    /**
     * The file to write.
     */
    @OutputFile
    public abstract RegularFileProperty getOutputFile();

    /**
     * Writes the README.
     */
    @TaskAction
    public void generate() throws IOException {
        Path template = getTemplate().get().getAsFile().toPath();
        try {
            TextFiles.write(getOutputFile().get().getAsFile().toPath(),
                    Tokens.replace(Files.readString(template), getValues().get(), "{{", "}}"));
        } catch (IllegalArgumentException e) {
            throw new GradleException(template + ": " + e.getMessage() + ". Add them to readmeGenerator.values.", e);
        }
    }
}
