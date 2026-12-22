package dev.gradle.toolkit.utilities.dataoperations;

import dev.gradle.toolkit.fileutils.TextFiles;
import dev.gradle.toolkit.jsonutils.JsonParseException;
import dev.gradle.toolkit.yamlutils.YamlParseException;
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
import java.util.ArrayList;
import java.util.List;

/**
 * Checks that JSON and YAML files are well-formed and reports every one that is not.
 */
@DisableCachingByDefault(because = "Parsing is faster than loading from the cache")
public abstract class ValidateData extends DefaultTask {
    /**
     * The files and directories to check. Every file must be JSON or YAML.
     */
    @InputFiles
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract ConfigurableFileCollection getSources();

    /**
     * Whether to accept an unquoted yes, no, on or off as a YAML value. By default, it is an error.
     */
    @Input
    public abstract Property<Boolean> getAllowBooleanWords();

    /**
     * The report to write.
     */
    @OutputFile
    public abstract RegularFileProperty getReportFile();

    /**
     * Checks the files.
     */
    @TaskAction
    public void validate() throws IOException {
        List<String> problems = new ArrayList<>();
        int count = 0;
        for (File file : getSources().getAsFileTree()) {
            count++;
            try {
                DataFormat.of(file.toPath()).validate(file.toPath());
                if (!getAllowBooleanWords().get()) {
                    problems.addAll(DataFormat.findBooleanWords(file.toPath()));
                }
            } catch (JsonParseException | YamlParseException | GradleException e) {
                problems.add(e.getMessage());
            }
        }
        String report = problems.isEmpty() ? count + " files are valid.\n" : String.join("\n", problems) + "\n";
        TextFiles.write(getReportFile().get().getAsFile().toPath(), report);
        if (!problems.isEmpty()) {
            throw new GradleException(report.strip());
        }
    }
}
