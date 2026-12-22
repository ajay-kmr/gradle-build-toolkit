package dev.gradle.toolkit.project.environmentconfig;

import dev.gradle.toolkit.fileutils.TextFiles;
import dev.gradle.toolkit.jsonutils.DataMerge;
import dev.gradle.toolkit.propertiesutils.PropertyFiles;
import dev.gradle.toolkit.yamlutils.BooleanWord;
import dev.gradle.toolkit.yamlutils.Yaml;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputDirectory;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Merges {@code <name>.<ext>} with {@code <name>-<environment>.<ext>}.
 */
@DisableCachingByDefault(because = "Merging is faster than loading from the cache")
public abstract class GenerateEnvironmentConfig extends DefaultTask {
    /**
     * The environment.
     */
    @Input
    @Optional
    public abstract Property<String> getEnvironment();

    /**
     * The directory with the configuration files.
     */
    @InputDirectory
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract DirectoryProperty getConfigDirectory();

    /**
     * The base file name without extension.
     */
    @Input
    public abstract Property<String> getBaseName();

    /**
     * Whether to accept an unquoted yes, no, on or off as a YAML value. By default, it is an error.
     */
    @Input
    public abstract Property<Boolean> getAllowBooleanWords();

    /**
     * The directory to write to.
     */
    @OutputDirectory
    public abstract DirectoryProperty getOutputDirectory();

    /**
     * Writes the merged file.
     */
    @TaskAction
    public void generate() throws IOException {
        String environment = getEnvironment().getOrElse("");
        if (!environment.matches("[A-Za-z0-9._-]+")) {
            throw new GradleException("No valid environment is selected ('" + environment + "'). "
                    + "Use -Penvironment=<name> or set environmentConfig.environment.");
        }
        Path directory = getConfigDirectory().get().getAsFile().toPath();
        String name = getBaseName().get();
        String extension = List.of("properties", "yaml", "yml").stream()
                .filter(candidate -> Files.isRegularFile(directory.resolve(name + "." + candidate))).findFirst()
                .orElseThrow(() -> new GradleException("No base configuration " + name
                        + ".properties, .yaml or .yml in " + directory + "."));
        Path base = directory.resolve(name + "." + extension);
        Path override = directory.resolve(name + "-" + environment + "." + extension);
        if (!Files.isRegularFile(override)) {
            throw new GradleException("Environment '" + environment + "' has no configuration. Expected " + override + ".");
        }
        String merged;
        if (extension.equals("properties")) {
            Map<String, String> values = new TreeMap<>(PropertyFiles.load(base));
            values.putAll(PropertyFiles.load(override));
            merged = PropertyFiles.format(values);
        } else {
            rejectBooleanWords(base, override);
            merged = Yaml.format(DataMerge.merge(Yaml.parse(base), Yaml.parse(override)));
        }
        TextFiles.write(getOutputDirectory().get().getAsFile().toPath().resolve(name + "." + extension), merged);
    }

    private void rejectBooleanWords(Path... files) throws IOException {
        List<String> problems = new ArrayList<>();
        for (Path file : files) {
            // Parsing first reports a malformed file with its position.
            Yaml.parse(file);
            for (BooleanWord word : Yaml.findBooleanWords(Files.readString(file), file.toString())) {
                problems.add(word.describe() + " Set environmentConfig.allowBooleanWords to accept it.");
            }
        }
        if (!getAllowBooleanWords().get() && !problems.isEmpty()) {
            throw new GradleException(String.join("\n", problems));
        }
    }
}
