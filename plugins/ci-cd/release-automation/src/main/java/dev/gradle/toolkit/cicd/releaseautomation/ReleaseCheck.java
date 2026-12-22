package dev.gradle.toolkit.cicd.releaseautomation;

import dev.gradle.toolkit.gitutils.GitException;
import dev.gradle.toolkit.gitutils.GitProvider;
import dev.gradle.toolkit.gitutils.GitRepository;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

/**
 * Checks release conditions without changing anything.
 */
@UntrackedTask(because = "The state comes from the Git repository, which Gradle does not track")
public abstract class ReleaseCheck extends AbstractReleaseTask {
    /**
     * Checks the conditions.
     */
    @TaskAction
    public void check() throws GitException {
        try (GitRepository repository = GitProvider.create()
                .openRepository(getRepositoryDirectory().get().getAsFile().toPath())) {
            requireReleasable(repository);
        }
        getLogger().lifecycle("{} can be released as {}.", getReleaseVersion().get(), tagName());
    }
}
