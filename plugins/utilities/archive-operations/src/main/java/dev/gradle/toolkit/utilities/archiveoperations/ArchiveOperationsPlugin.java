package dev.gradle.toolkit.utilities.archiveoperations;

import org.gradle.api.Plugin;
import org.gradle.api.Project;

/**
 * Makes the archive task types available by their simple names.
 */
public final class ArchiveOperationsPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        project.getExtensions().getExtraProperties().set("CreateArchive", CreateArchive.class);
        project.getExtensions().getExtraProperties().set("ExtractArchive", ExtractArchive.class);
        project.getTasks().withType(ExtractArchive.class).configureEach(task -> {
            task.getMaxEntries().convention(100_000L);
            task.getMaxBytes().convention(4L << 30);
        });
    }
}
