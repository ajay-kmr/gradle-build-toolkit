package dev.gradle.toolkit.cicd.buildmetadata;

import dev.gradle.toolkit.fileutils.TextFiles;
import dev.gradle.toolkit.jsonutils.Json;
import dev.gradle.toolkit.metadatautils.ArtifactRecord;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.RegularFileProperty;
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

/**
 * Describes built files. It shares no base class with the others, because it has neither coordinates nor attributes.
 */
@DisableCachingByDefault(because = "Hashing is about as fast as loading from the cache")
public abstract class GenerateArtifactMetadata extends DefaultTask {
    /**
     * The files to describe.
     */
    @InputFiles
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract ConfigurableFileCollection getArtifacts();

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
        List<Map<String, Object>> records = ArtifactRecord.ofAll(
                getArtifacts().getFiles().stream().map(File::toPath).toList()).stream().map(ArtifactRecord::toMap).toList();
        TextFiles.write(getOutputFile().get().getAsFile().toPath(), Json.format(Map.of("artifacts", records)));
    }
}
