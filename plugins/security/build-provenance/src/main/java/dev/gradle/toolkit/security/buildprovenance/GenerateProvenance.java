package dev.gradle.toolkit.security.buildprovenance;

import dev.gradle.toolkit.fileutils.TextFiles;
import dev.gradle.toolkit.gitutils.GitCommit;
import dev.gradle.toolkit.gitutils.GitProvider;
import dev.gradle.toolkit.gitutils.GitRepository;
import dev.gradle.toolkit.gitutils.NotARepositoryException;
import dev.gradle.toolkit.jsonutils.Json;
import dev.gradle.toolkit.metadatautils.ArtifactRecord;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Writes an in-toto statement with a SLSA provenance predicate.
 */
@UntrackedTask(because = "The source comes from the Git repository, which Gradle does not track")
public abstract class GenerateProvenance extends DefaultTask {
    /**
     * The files to describe.
     */
    @InputFiles
    @PathSensitive(PathSensitivity.NAME_ONLY)
    public abstract ConfigurableFileCollection getArtifacts();

    /**
     * A URI that identifies what ran the build.
     */
    @Input
    public abstract Property<String> getBuilderId();

    /**
     * The Gradle version.
     */
    @Input
    public abstract Property<String> getGradleVersion();

    /**
     * A directory inside the source repository.
     */
    @Internal
    public abstract DirectoryProperty getRepositoryDirectory();

    /**
     * The file to write.
     */
    @OutputFile
    public abstract RegularFileProperty getOutputFile();

    /**
     * Writes the statement.
     */
    @TaskAction
    public void generate() throws IOException {
        List<ArtifactRecord> artifacts =
                ArtifactRecord.ofAll(getArtifacts().getFiles().stream().map(File::toPath).toList());
        if (artifacts.isEmpty()) {
            throw new GradleException("There are no artifacts to describe. Set buildProvenance.artifacts.");
        }
        Map<String, Object> internal = new LinkedHashMap<>();
        internal.put("signed", false);
        internal.put("notice", "This statement is unsigned, so it does not prove who produced the artifacts.");
        internal.put("gradleVersion", getGradleVersion().get());
        Map<String, Object> definition = new LinkedHashMap<>();
        definition.put("buildType", "urn:gradle-build-toolkit:build-type:gradle");
        definition.put("externalParameters", Map.of());
        source(internal).ifPresent(source -> definition.put("resolvedDependencies", List.of(source)));
        definition.put("internalParameters", internal);

        Map<String, Object> predicate = new LinkedHashMap<>();
        predicate.put("buildDefinition", definition);
        predicate.put("runDetails", Map.of("builder", Map.of("id", getBuilderId().get())));
        Map<String, Object> statement = new LinkedHashMap<>();
        statement.put("_type", "https://in-toto.io/Statement/v1");
        statement.put("subject", artifacts.stream().map(GenerateProvenance::subject).toList());
        statement.put("predicateType", "https://slsa.dev/provenance/v1");
        statement.put("predicate", predicate);
        TextFiles.write(getOutputFile().get().getAsFile().toPath(), Json.format(statement));
        getLogger().lifecycle("Wrote unsigned provenance to {}", getOutputFile().get().getAsFile());
    }

    private static Map<String, Object> subject(ArtifactRecord artifact) {
        Map<String, Object> subject = new LinkedHashMap<>();
        subject.put("name", artifact.name());
        subject.put("digest", Map.of("sha256", artifact.sha256()));
        return subject;
    }

    private Optional<Map<String, Object>> source(Map<String, Object> internal) throws IOException {
        try (GitRepository repository = GitProvider.create()
                .openRepository(getRepositoryDirectory().get().getAsFile().toPath())) {
            Optional<GitCommit> commit = repository.getLatestCommit();
            if (commit.isEmpty()) {
                return Optional.empty();
            }
            internal.put("uncommittedChanges", repository.hasUncommittedChanges());
            Map<String, Object> source = new LinkedHashMap<>();
            repository.getRemoteUrl("origin").ifPresent(url -> source.put("uri", "git+" + url));
            source.put("digest", Map.of("gitCommit", commit.get().id()));
            return Optional.of(source);
        } catch (NotARepositoryException e) {
            getLogger().warn("The source is omitted from the provenance: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
