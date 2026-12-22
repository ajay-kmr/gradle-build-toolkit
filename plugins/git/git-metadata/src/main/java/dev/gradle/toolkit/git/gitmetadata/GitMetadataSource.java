package dev.gradle.toolkit.git.gitmetadata;

import dev.gradle.toolkit.gitutils.GitException;
import dev.gradle.toolkit.gitutils.GitMetadata;
import dev.gradle.toolkit.gitutils.GitProvider;
import dev.gradle.toolkit.gitutils.GitRepository;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.ValueSource;
import org.gradle.api.provider.ValueSourceParameters;

import java.util.Map;
import java.util.TreeMap;

/**
 * Reads Git metadata so that the configuration cache tracks it.
 */
public abstract class GitMetadataSource implements ValueSource<Map<String, String>, GitMetadataSource.Parameters> {
    /**
     * The parameters of the source.
     */
    public interface Parameters extends ValueSourceParameters {
        /**
         * A directory inside the repository.
         */
        DirectoryProperty getRepositoryDirectory();
    }

    @Override
    public Map<String, String> obtain() {
        try (GitRepository repository = GitProvider.create()
                .openRepository(getParameters().getRepositoryDirectory().get().getAsFile().toPath())) {
            GitMetadata metadata = repository.getMetadata();
            Map<String, String> values = new TreeMap<>();
            metadata.branch().ifPresent(branch -> values.put("git.branch", branch));
            metadata.commit().ifPresent(commit -> {
                values.put("git.commit", commit.id());
                values.put("git.commit.short", commit.shortId());
                values.put("git.commit.time", commit.time().toString());
            });
            values.put("git.tags", String.join(",", metadata.headTags()));
            values.put("git.dirty", String.valueOf(metadata.dirty()));
            values.put("git.detached", String.valueOf(metadata.branch().isEmpty()));
            values.put("git.shallow", String.valueOf(metadata.shallow()));
            return values;
        } catch (GitException e) {
            throw new GradleException(e.getMessage() + ". Set gitMetadata.repositoryDirectory to a directory in a Git "
                    + "repository.", e);
        }
    }
}
