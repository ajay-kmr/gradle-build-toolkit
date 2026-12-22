package dev.gradle.toolkit.utilities.fileoperations;

import dev.gradle.toolkit.fileutils.Checksums;
import dev.gradle.toolkit.fileutils.SafePaths;
import dev.gradle.toolkit.fileutils.TextFiles;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

import java.io.File;
import java.io.IOException;
import java.util.TreeMap;

/**
 * Writes file digests in the format that {@code sha256sum --check} reads.
 */
@DisableCachingByDefault(because = "Hashing is about as fast as loading from the cache")
public abstract class ChecksumFiles extends DefaultTask {
    /**
     * The files to hash.
     */
    @InputFiles
    @PathSensitive(PathSensitivity.NAME_ONLY)
    public abstract ConfigurableFileCollection getSources();

    /**
     * The digest algorithm, such as SHA-256.
     */
    @Input
    public abstract Property<String> getAlgorithm();

    /**
     * The name of the file to write in the output directory.
     */
    @Input
    public abstract Property<String> getFileName();

    /**
     * The directory to write to.
     */
    @OutputDirectory
    public abstract DirectoryProperty getOutputDirectory();

    /**
     * Writes the digests.
     */
    @TaskAction
    public void write() throws IOException {
        TreeMap<String, String> digests = new TreeMap<>();
        for (File file : getSources().getAsFileTree()) {
            if (digests.put(file.getName(), Checksums.digest(file.toPath(), getAlgorithm().get())) != null) {
                throw new GradleException("Two files are named '" + file.getName() + "'. Use a separate task for each.");
            }
        }
        StringBuilder text = new StringBuilder();
        digests.forEach((name, digest) -> text.append(digest).append("  ").append(name).append('\n'));
        TextFiles.write(SafePaths.resolveInside(
                getOutputDirectory().get().getAsFile().toPath(), getFileName().get()), text.toString());
    }
}
