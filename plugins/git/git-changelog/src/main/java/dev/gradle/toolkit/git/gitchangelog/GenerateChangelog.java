package dev.gradle.toolkit.git.gitchangelog;

import dev.gradle.toolkit.fileutils.TextFiles;
import dev.gradle.toolkit.gitutils.GitProvider;
import dev.gradle.toolkit.gitutils.GitRepository;
import dev.gradle.toolkit.gitutils.TagDistance;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

import java.io.IOException;
import java.util.Optional;

/**
 * Generates a changelog for a commit range.
 */
@UntrackedTask(because = "The commits come from the Git repository, which Gradle does not track")
public abstract class GenerateChangelog extends DefaultTask {
    /**
     * A directory inside the repository.
     */
    @Internal
    public abstract DirectoryProperty getRepositoryDirectory();

    /**
     * The revision to start after.
     */
    @Input
    @org.gradle.api.tasks.Optional
    public abstract Property<String> getFrom();

    /**
     * The last revision to include.
     */
    @Input
    public abstract Property<String> getTo();

    /**
     * The prefix of release tags.
     */
    @Input
    public abstract Property<String> getTagPrefix();

    /**
     * The heading.
     */
    @Input
    public abstract Property<String> getTitle();

    /**
     * The file to write.
     */
    @OutputFile
    public abstract RegularFileProperty getOutputFile();

    /**
     * Writes the changelog.
     */
    @TaskAction
    public void generate() throws IOException {
        try (GitRepository repository = GitProvider.create()
                .openRepository(getRepositoryDirectory().get().getAsFile().toPath())) {
            Optional<String> from = getFrom().isPresent() ? Optional.of(getFrom().get())
                    : repository.getNearestTag(getTagPrefix().get()).map(TagDistance::tag);
            String text = ChangelogFormatter.format(getTitle().get(), repository.getCommitsBetween(from, getTo().get()));
            TextFiles.write(getOutputFile().get().getAsFile().toPath(), text);
        }
    }
}
