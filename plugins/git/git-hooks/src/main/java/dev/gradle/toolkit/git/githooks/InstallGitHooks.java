package dev.gradle.toolkit.git.githooks;

import dev.gradle.toolkit.gitutils.GitProvider;
import dev.gradle.toolkit.gitutils.GitRepository;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;

/**
 * Writes hooks. Nothing is written unless every hook can be.
 */
@UntrackedTask(because = "It changes the Git repository, which Gradle does not track")
public abstract class InstallGitHooks extends DefaultTask {
    private static final String MARKER = "# Installed by the git-hooks Gradle plugin. Changes are overwritten.";
    private static final Set<String> CLIENT_HOOKS = Set.of("applypatch-msg", "pre-applypatch", "post-applypatch",
            "pre-commit", "pre-merge-commit", "prepare-commit-msg", "commit-msg", "post-commit", "pre-rebase",
            "post-checkout", "post-merge", "pre-push", "post-rewrite", "pre-auto-gc");

    /**
     * A directory inside the repository.
     */
    @Internal
    public abstract DirectoryProperty getRepositoryDirectory();

    /**
     * Shell commands by hook name.
     */
    @Input
    public abstract MapProperty<String, String> getHooks();

    /**
     * Whether to replace hooks that this plugin did not write.
     */
    @Input
    public abstract Property<Boolean> getOverwriteExisting();

    /**
     * Writes the hooks.
     */
    @TaskAction
    public void install() throws IOException {
        Map<String, String> hooks = getHooks().get();
        if (hooks.isEmpty()) {
            throw new GradleException("No hooks are configured. Add entries to gitHooks.hooks.");
        }
        Path directory;
        try (GitRepository repository = GitProvider.create()
                .openRepository(getRepositoryDirectory().get().getAsFile().toPath())) {
            directory = repository.getHooksDirectory();
        }
        for (String name : hooks.keySet()) {
            if (!CLIENT_HOOKS.contains(name)) {
                throw new GradleException("'" + name + "' in gitHooks.hooks is not a Git client hook.");
            }
            Path file = directory.resolve(name);
            if (Files.exists(file) && !getOverwriteExisting().get() && !Files.readString(file).contains(MARKER)) {
                throw new GradleException("Hook " + file + " already exists and was not written by this plugin. "
                        + "Remove it, or set gitHooks.overwriteExisting to true.");
            }
        }
        Files.createDirectories(directory);
        for (Map.Entry<String, String> hook : hooks.entrySet()) {
            Path file = directory.resolve(hook.getKey());
            Files.writeString(file, "#!/bin/sh\n" + MARKER + "\nset -e\n" + hook.getValue().strip() + "\n");
            if (!file.toFile().setExecutable(true)) {
                throw new GradleException("Cannot make " + file + " executable.");
            }
            getLogger().lifecycle("Installed {}", file);
        }
    }
}
