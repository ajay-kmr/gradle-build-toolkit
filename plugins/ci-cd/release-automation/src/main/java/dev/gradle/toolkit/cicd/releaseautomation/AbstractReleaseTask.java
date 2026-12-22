package dev.gradle.toolkit.cicd.releaseautomation;

import dev.gradle.toolkit.gitutils.GitException;
import dev.gradle.toolkit.gitutils.GitRepository;
import dev.gradle.toolkit.validationutils.Rules;
import dev.gradle.toolkit.validationutils.ValidationResult;
import dev.gradle.toolkit.validationutils.Violation;
import dev.gradle.toolkit.versionutils.SemanticVersion;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.UntrackedTask;

import java.util.ArrayList;
import java.util.List;

/**
 * The checks that every release task makes.
 */
@UntrackedTask(because = "The state comes from the Git repository, which Gradle does not track")
public abstract class AbstractReleaseTask extends DefaultTask {
    /**
     * A directory inside the repository.
     */
    @Internal
    public abstract DirectoryProperty getRepositoryDirectory();

    /**
     * The version to release.
     */
    @Input
    public abstract Property<String> getReleaseVersion();

    /**
     * The text before the version in the tag.
     */
    @Input
    public abstract Property<String> getTagPrefix();

    /**
     * The branch rule.
     */
    @Input
    @Optional
    public abstract Property<String> getReleaseBranchPattern();

    /**
     * Returns the name of the release tag.
     */
    protected String tagName() {
        return getTagPrefix().get() + getReleaseVersion().get();
    }

    /**
     * Fails with every reason why the current commit cannot be released.
     */
    protected void requireReleasable(GitRepository repository) throws GitException {
        List<Violation> violations = new ArrayList<>();
        String version = getReleaseVersion().get();
        if (SemanticVersion.tryParse(version).isEmpty() || version.endsWith("-SNAPSHOT")) {
            violations.add(new Violation("version", "'" + version + "' is not a semantic release version.",
                    "Set releaseAutomation.version or the project version, for example to 1.2.3."));
        }
        if (repository.hasUncommittedChanges()) {
            violations.add(new Violation("working tree", "there are uncommitted changes.", "Commit or remove them."));
        }
        if (repository.getTags().stream().anyMatch(tag -> tag.name().equals(tagName()))) {
            violations.add(new Violation("tag", "'" + tagName() + "' already exists.", "Release a new version."));
        }
        ValidationResult result = new ValidationResult(violations);
        if (getReleaseBranchPattern().isPresent()) {
            result = result.and(Rules.matches("branch", repository.getCurrentBranch().orElse("(detached)"),
                    getReleaseBranchPattern().get(),
                    "Release from a matching branch or change releaseAutomation.releaseBranchPattern."));
        }
        if (!result.isValid()) {
            throw new GradleException(result.describe("Cannot release " + version + ":"));
        }
    }
}
