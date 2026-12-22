package dev.gradle.toolkit.utilities.fileoperations;

import dev.gradle.toolkit.fileutils.SafePaths;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.FileVisitDetails;
import org.gradle.api.file.FileVisitor;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

/**
 * Writes each source file to one destination. All destinations are checked before anything is written.
 */
@DisableCachingByDefault(because = "Copying is faster than loading from the cache")
public abstract class FileTransformTask extends DefaultTask {
    /**
     * The files and directories to read. Files in a directory keep their relative paths.
     */
    @InputFiles
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract ConfigurableFileCollection getSources();

    /**
     * New relative paths by current relative path.
     */
    @Input
    public abstract MapProperty<String, String> getRenames();

    /**
     * The directory that every destination must be inside.
     */
    @OutputDirectory
    public abstract DirectoryProperty getOutputDirectory();

    /**
     * Processes the files.
     */
    @TaskAction
    public void process() throws IOException {
        Map<String, Path> sources = new TreeMap<>();
        getSources().getAsFileTree().visit(new FileVisitor() {
            @Override
            public void visitDir(FileVisitDetails details) {
                // Directories are created when a file needs them.
            }

            @Override
            public void visitFile(FileVisitDetails details) {
                Path file = details.getFile().toPath();
                Path other = sources.put(details.getPath(), file);
                if (other != null && !other.equals(file)) {
                    throw new GradleException(other + " and " + file + " have the same relative path. Rename one.");
                }
            }
        });
        Map<String, String> renames = getRenames().get();
        Path root = getOutputDirectory().get().getAsFile().toPath();
        Map<Path, Path> destinations = new TreeMap<>();
        for (Map.Entry<String, Path> source : sources.entrySet()) {
            Path target = SafePaths.resolveInside(root, renames.getOrDefault(source.getKey(), source.getKey()));
            Path other = destinations.put(target, source.getValue());
            if (other != null) {
                throw new GradleException(other + " and " + source.getValue() + " would both be written to " + target + ".");
            }
        }
        for (Map.Entry<Path, Path> entry : destinations.entrySet()) {
            Files.createDirectories(entry.getKey().getParent());
            transform(entry.getValue(), entry.getKey());
        }
    }

    /**
     * Writes one destination file, whose directory exists.
     */
    protected abstract void transform(Path source, Path target) throws IOException;
}
