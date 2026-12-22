package dev.gradle.toolkit.utilities.archiveoperations;

import dev.gradle.toolkit.archiveutils.Archives;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.tasks.InputDirectory;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

import java.io.IOException;

/**
 * Creates a reproducible archive of a directory.
 */
@DisableCachingByDefault(because = "Archives are large and quick to create")
public abstract class CreateArchive extends DefaultTask {
    /**
     * The directory to archive.
     */
    @InputDirectory
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract DirectoryProperty getSourceDirectory();

    /**
     * The archive to write. Its extension selects the format.
     */
    @OutputFile
    public abstract RegularFileProperty getArchiveFile();

    /**
     * Writes the archive.
     */
    @TaskAction
    public void create() throws IOException {
        Archives.create(getSourceDirectory().get().getAsFile().toPath(), getArchiveFile().get().getAsFile().toPath());
    }
}
