package dev.gradle.toolkit.conventions.springbootservicelibrary;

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
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Provides the SpotBugs exclude filter: the repository's own file, or else the one bundled with the plugin.
 */
@DisableCachingByDefault(because = "Copying one small file is faster than caching it")
public abstract class SpotbugsExcludeFilter extends DefaultTask {
    /**
     * The repository's filter. It may be missing.
     */
    @InputFiles
    @PathSensitive(PathSensitivity.NONE)
    public abstract ConfigurableFileCollection getRepositoryFilter();

    /**
     * The filter that SpotBugs uses.
     */
    @OutputFile
    public abstract RegularFileProperty getFilter();

    /**
     * Copies the filter.
     */
    @TaskAction
    public void copy() throws IOException {
        Path target = getFilter().get().getAsFile().toPath();
        File own = getRepositoryFilter().getSingleFile();
        if (own.isFile()) {
            Files.copy(own.toPath(), target, StandardCopyOption.REPLACE_EXISTING);
            return;
        }
        try (InputStream bundled = SpotbugsExcludeFilter.class.getResourceAsStream("spotbugs-exclude.xml")) {
            Files.copy(bundled, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
