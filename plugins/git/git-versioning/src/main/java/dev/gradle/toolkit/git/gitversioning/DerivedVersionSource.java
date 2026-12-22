package dev.gradle.toolkit.git.gitversioning;

import dev.gradle.toolkit.gitutils.GitException;
import dev.gradle.toolkit.gitutils.GitMetadata;
import dev.gradle.toolkit.gitutils.GitProvider;
import dev.gradle.toolkit.gitutils.GitRepository;
import dev.gradle.toolkit.gitutils.TagDistance;
import dev.gradle.toolkit.versionutils.SemanticVersion;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.provider.ValueSource;
import org.gradle.api.provider.ValueSourceParameters;

import java.util.Optional;

/**
 * Derives the version so that the configuration cache tracks it.
 */
public abstract class DerivedVersionSource implements ValueSource<String, DerivedVersionSource.Parameters> {
    /**
     * The parameters of the source.
     */
    public interface Parameters extends ValueSourceParameters {
        /**
         * A directory inside the repository.
         */
        DirectoryProperty getRepositoryDirectory();

        /**
         * The version tag prefix.
         */
        Property<String> getTagPrefix();

        /**
         * The version before the first tag.
         */
        Property<String> getInitialVersion();
    }

    @Override
    public String obtain() {
        String prefix = getParameters().getTagPrefix().get();
        try (GitRepository repository = GitProvider.create()
                .openRepository(getParameters().getRepositoryDirectory().get().getAsFile().toPath())) {
            GitMetadata metadata = repository.getMetadata();
            Optional<TagDistance> tag = repository.getNearestTag(prefix);
            if (tag.isEmpty() && metadata.shallow()) {
                throw new GradleException("No version tag is reachable because this is a shallow clone. "
                        + "Fetch the full history and tags, for example with 'git fetch --unshallow --tags'.");
            }
            String commit = metadata.commit().orElseThrow(() -> new GradleException(
                    "Cannot derive a version because the repository has no commits. Create the first commit.")).shortId();
            if (tag.isEmpty()) {
                return VersionDerivation.derive(SemanticVersion.parse(getParameters().getInitialVersion().get()), false,
                        repository.getCommitsBetween(Optional.empty(), "HEAD").size(), commit, metadata.dirty());
            }
            SemanticVersion base = SemanticVersion.tryParse(tag.get().tag().substring(prefix.length()))
                    .orElseThrow(() -> new GradleException("Tag '" + tag.get().tag() + "' is not '" + prefix
                            + "' followed by a semantic version. Rename the tag or change gitVersioning.tagPrefix."));
            return VersionDerivation.derive(base, true, tag.get().distance(), commit, metadata.dirty());
        } catch (GitException e) {
            throw new GradleException(e.getMessage() + ". Check gitVersioning.repositoryDirectory.", e);
        }
    }
}
