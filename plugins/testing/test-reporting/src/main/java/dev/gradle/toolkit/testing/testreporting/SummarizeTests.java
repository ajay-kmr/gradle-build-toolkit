package dev.gradle.toolkit.testing.testreporting;

import dev.gradle.toolkit.fileutils.TextFiles;
import dev.gradle.toolkit.jsonutils.Json;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * Reads JUnit XML results and writes their totals.
 */
@UntrackedTask(because = "Declaring the results as input would make this depend on the tests that it must outlive")
public abstract class SummarizeTests extends DefaultTask {
    /**
     * The directory that holds the results of all test tasks.
     */
    @Internal
    public abstract DirectoryProperty getResultsDirectory();

    /**
     * The file to write.
     */
    @OutputFile
    public abstract RegularFileProperty getOutputFile();

    /**
     * Writes the summary.
     */
    @TaskAction
    public void summarize() throws IOException {
        Path directory = getResultsDirectory().get().getAsFile().toPath();
        List<Path> files = List.of();
        if (Files.isDirectory(directory)) {
            try (Stream<Path> walk = Files.walk(directory)) {
                files = walk.filter(file -> file.getFileName().toString().matches("TEST-.*\\.xml")).sorted().toList();
            }
        }
        TextFiles.write(getOutputFile().get().getAsFile().toPath(), Json.format(TestSummary.read(files).toMap()));
    }
}
