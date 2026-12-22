package dev.gradle.toolkit.git.githooks;

import org.gradle.api.Plugin;
import org.gradle.api.Project;

/**
 * Installs Git hooks on request.
 */
public final class GitHooksPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        GitHooksExtension extension = project.getExtensions().create("gitHooks", GitHooksExtension.class);
        extension.getRepositoryDirectory().convention(project.getLayout().getProjectDirectory());
        extension.getOverwriteExisting().convention(false);
        project.getTasks().register("installGitHooks", InstallGitHooks.class, task -> {
            task.setGroup("build setup");
            task.setDescription("Installs the configured Git hooks into this repository.");
            task.getRepositoryDirectory().set(extension.getRepositoryDirectory());
            task.getHooks().set(extension.getHooks());
            task.getOverwriteExisting().set(extension.getOverwriteExisting());
        });
    }
}
