package dev.gradle.toolkit.project.projectreport;

import dev.gradle.toolkit.fileutils.TextFiles;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

import java.io.IOException;
import java.util.List;

/**
 * Writes the project report.
 */
@DisableCachingByDefault(because = "Writing a small file is faster than loading it from the cache")
public abstract class GenerateProjectReport extends DefaultTask {
    /**
     * The group, name and version.
     */
    @Input
    public abstract Property<String> getCoordinates();

    /**
     * The implementation classes of applied plugins.
     */
    @Input
    public abstract ListProperty<String> getPluginClasses();

    /**
     * The paths of subprojects.
     */
    @Input
    public abstract ListProperty<String> getModules();

    /**
     * Declared dependencies by configuration.
     */
    @Input
    public abstract MapProperty<String, List<String>> getDeclaredDependencies();

    /**
     * The file to write.
     */
    @OutputFile
    public abstract RegularFileProperty getOutputFile();

    /**
     * Writes the report.
     */
    @TaskAction
    public void write() throws IOException {
        StringBuilder text = new StringBuilder("# ").append(getCoordinates().get()).append('\n');
        section(text, "## Modules", getModules().get());
        text.append("\n## Declared dependencies\n");
        if (getDeclaredDependencies().get().isEmpty()) {
            text.append("\nNone\n");
        }
        getDeclaredDependencies().get().forEach((name, values) -> section(text, "### " + name, values));
        section(text, "## Applied plugins", getPluginClasses().get());
        TextFiles.write(getOutputFile().get().getAsFile().toPath(), text.toString());
        getLogger().lifecycle("Project report: {}", getOutputFile().get().getAsFile());
    }

    private static void section(StringBuilder text, String heading, List<String> values) {
        text.append('\n').append(heading).append("\n\n");
        (values.isEmpty() ? List.of("None") : values).forEach(
                value -> text.append(values.isEmpty() ? "" : "- ").append(value).append('\n'));
    }
}
