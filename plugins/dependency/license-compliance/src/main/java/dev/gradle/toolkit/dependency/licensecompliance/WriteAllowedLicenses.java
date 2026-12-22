package dev.gradle.toolkit.dependency.licensecompliance;

import dev.gradle.toolkit.fileutils.TextFiles;
import dev.gradle.toolkit.jsonutils.Json;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Writes the allow list in the format of the license report plugin.
 */
@DisableCachingByDefault(because = "Writing a small file is faster than loading it from the cache")
public abstract class WriteAllowedLicenses extends DefaultTask {
    /**
     * Names of allowed licenses.
     */
    @Input
    public abstract ListProperty<String> getAllowedLicenses();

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
        List<Map<String, String>> entries =
                getAllowedLicenses().get().stream().map(name -> Map.of("moduleLicense", name)).toList();
        TextFiles.write(getOutputFile().get().getAsFile().toPath(), Json.format(Map.of("allowedLicenses", entries)));
    }
}
