package dev.gradle.toolkit.project.propertiesvalidator;

import dev.gradle.toolkit.fileutils.TextFiles;
import dev.gradle.toolkit.propertiesutils.PropertyFiles;
import dev.gradle.toolkit.validationutils.Rules;
import dev.gradle.toolkit.validationutils.ValidationResult;
import dev.gradle.toolkit.validationutils.Violation;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.MapProperty;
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
 * Checks properties files and reports every violation. Values are not shown, since they may be secret.
 */
@DisableCachingByDefault(because = "Validation is faster than loading from the cache")
public abstract class ValidateProperties extends DefaultTask {
    /**
     * The files to check.
     */
    @InputFiles
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract ConfigurableFileCollection getSources();

    /**
     * Keys that must have a value.
     */
    @Input
    public abstract ListProperty<String> getRequiredKeys();

    /**
     * Patterns by key.
     */
    @Input
    public abstract MapProperty<String, String> getValuePatterns();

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
        if (getSources().isEmpty() && !(getRequiredKeys().get().isEmpty() && getValuePatterns().get().isEmpty())) {
            throw new GradleException("propertiesValidator has rules but no files to check. "
                    + "Add files to propertiesValidator.sources.");
        }
        ValidationResult result = ValidationResult.valid();
        for (File file : getSources()) {
            if (!file.isFile()) {
                result = result.and(new ValidationResult(List.of(new Violation(file.toString(), "the file does not exist.",
                        "Create it or remove it from propertiesValidator.sources."))));
                continue;
            }
            Map<String, String> values = PropertyFiles.load(file.toPath());
            result = result.and(Rules.requiredKeys(file.toString(), values, getRequiredKeys().get()));
            for (Map.Entry<String, String> rule : new TreeMap<>(getValuePatterns().get()).entrySet()) {
                String value = values.get(rule.getKey());
                if (value != null && !value.matches(rule.getValue())) {
                    result = result.and(new ValidationResult(List.of(new Violation(file.toString(),
                            "the value of '" + rule.getKey() + "' does not match '" + rule.getValue() + "'.",
                            "Correct the value or the pattern in propertiesValidator.valuePatterns."))));
                }
            }
        }
        String report = result.isValid() ? "Valid\n" : result.describe("Properties validation failed:") + "\n";
        TextFiles.write(getReportFile().get().getAsFile().toPath(), report);
        if (!result.isValid()) {
            throw new GradleException(report.strip());
        }
    }
}
