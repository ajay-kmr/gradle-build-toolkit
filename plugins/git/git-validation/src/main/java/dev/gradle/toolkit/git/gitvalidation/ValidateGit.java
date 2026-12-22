package dev.gradle.toolkit.git.gitvalidation;

import dev.gradle.toolkit.gitutils.GitCommit;
import dev.gradle.toolkit.gitutils.GitException;
import dev.gradle.toolkit.gitutils.GitProvider;
import dev.gradle.toolkit.gitutils.GitRepository;
import dev.gradle.toolkit.validationutils.Rules;
import dev.gradle.toolkit.validationutils.ValidationResult;
import dev.gradle.toolkit.validationutils.Violation;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

import java.util.List;

/**
 * Checks Git rules and reports every violation.
 */
@UntrackedTask(because = "The state comes from the Git repository, which Gradle does not track")
public abstract class ValidateGit extends DefaultTask {
    /**
     * A directory inside the repository.
     */
    @Internal
    public abstract DirectoryProperty getRepositoryDirectory();

    /**
     * The branch name to check instead of the checked-out one.
     */
    @Input
    @Optional
    public abstract Property<String> getBranch();

    /**
     * The branch name rule.
     */
    @Input
    @Optional
    public abstract Property<String> getBranchPattern();

    /**
     * The commit message rule.
     */
    @Input
    @Optional
    public abstract Property<String> getCommitMessagePattern();

    /**
     * Whether uncommitted changes are an error.
     */
    @Input
    public abstract Property<Boolean> getRequireCleanWorkingTree();

    /**
     * Checks the rules.
     */
    @TaskAction
    public void validate() throws GitException {
        if (!getBranchPattern().isPresent() && !getCommitMessagePattern().isPresent()
                && !getRequireCleanWorkingTree().get()) {
            throw new GradleException("No Git rules are configured. Set gitValidation.branchPattern, "
                    + "gitValidation.commitMessagePattern or gitValidation.requireCleanWorkingTree.");
        }
        ValidationResult result = ValidationResult.valid();
        try (GitRepository repository = GitProvider.create()
                .openRepository(getRepositoryDirectory().get().getAsFile().toPath())) {
            if (getBranchPattern().isPresent()) {
                String branch = getBranch().getOrElse(repository.getCurrentBranch().orElse(""));
                result = result.and(branch.isEmpty()
                        ? violation("branch", "HEAD is detached, so there is no branch to check.",
                        "Set gitValidation.branch to the branch that CI builds.")
                        : Rules.matches("branch", branch, getBranchPattern().get(),
                        "Rename the branch or change gitValidation.branchPattern."));
            }
            if (getCommitMessagePattern().isPresent()) {
                String subject = repository.getLatestCommit().map(GitCommit::subject).orElse("");
                result = result.and(Rules.matches("commit message", subject, getCommitMessagePattern().get(),
                        "Reword the commit or change gitValidation.commitMessagePattern."));
            }
            if (getRequireCleanWorkingTree().get() && repository.hasUncommittedChanges()) {
                result = result.and(violation("working tree", "there are uncommitted changes.",
                        "Commit or stash them, or set gitValidation.requireCleanWorkingTree to false."));
            }
        }
        if (!result.isValid()) {
            throw new GradleException(result.describe("Git validation failed:"));
        }
    }

    private static ValidationResult violation(String source, String message, String remedy) {
        return new ValidationResult(List.of(new Violation(source, message, remedy)));
    }
}
