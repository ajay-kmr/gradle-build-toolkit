package dev.gradle.toolkit.cicd.releaseautomation;

import dev.gradle.toolkit.gitutils.GitException;
import dev.gradle.toolkit.gitutils.GitProvider;
import dev.gradle.toolkit.gitutils.GitRepository;
import org.gradle.api.GradleException;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

/**
 * Creates the release tag after repeating the release checks.
 */
@UntrackedTask(because = "It changes the Git repository, which Gradle does not track")
public abstract class CreateReleaseTag extends AbstractReleaseTask {
    /**
     * Whether the consumer opted in.
     */
    @Input
    public abstract Property<Boolean> getAllowTagging();

    /**
     * Creates the tag.
     */
    @TaskAction
    public void tag() throws GitException {
        if (!getAllowTagging().get()) {
            throw new GradleException("Tagging is not enabled. Set releaseAutomation.allowTagging to true.");
        }
        try (GitRepository repository = GitProvider.create()
                .openRepository(getRepositoryDirectory().get().getAsFile().toPath())) {
            requireReleasable(repository);
            repository.createTag(tagName(), "Release " + getReleaseVersion().get());
        }
        getLogger().lifecycle("Created tag {}. Publish it with: git push origin {}", tagName(), tagName());
    }
}
