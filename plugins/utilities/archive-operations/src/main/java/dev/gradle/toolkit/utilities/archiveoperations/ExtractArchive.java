package dev.gradle.toolkit.utilities.archiveoperations;

import dev.gradle.toolkit.archiveutils.ArchiveLimits;
import dev.gradle.toolkit.archiveutils.Archives;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

import java.io.IOException;

/**
 * Extracts an archive into a directory.
 */
@DisableCachingByDefault(because = "Extracting is about as fast as loading from the cache")
public abstract class ExtractArchive extends DefaultTask {
    /**
     * The archive to read.
     */
    @InputFile
    @PathSensitive(PathSensitivity.NAME_ONLY)
    public abstract RegularFileProperty getArchiveFile();

    /**
     * The directory that every entry must stay inside.
     */
    @OutputDirectory
    public abstract DirectoryProperty getOutputDirectory();

    /**
     * The most entries to accept.
     */
    @Input
    public abstract Property<Long> getMaxEntries();

    /**
     * The most uncompressed bytes to accept.
     */
    @Input
    public abstract Property<Long> getMaxBytes();

    /**
     * Extracts the archive.
     */
    @TaskAction
    public void extract() throws IOException {
        Archives.extract(getArchiveFile().get().getAsFile().toPath(), getOutputDirectory().get().getAsFile().toPath(),
                new ArchiveLimits(getMaxEntries().get(), getMaxBytes().get()));
    }
}
