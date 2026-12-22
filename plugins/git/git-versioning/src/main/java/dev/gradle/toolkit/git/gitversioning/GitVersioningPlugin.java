package dev.gradle.toolkit.git.gitversioning;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.provider.Provider;

/**
 * Derives a semantic version from Git tags.
 */
public final class GitVersioningPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        GitVersioningExtension extension =
                project.getExtensions().create("gitVersioning", GitVersioningExtension.class);
        extension.getRepositoryDirectory().convention(project.getLayout().getProjectDirectory());
        extension.getTagPrefix().convention("v");
        extension.getInitialVersion().convention("0.1.0");
        extension.getApplyToProject().convention(false);
        Provider<String> version = extension.getVersion();
        project.getTasks().register("printGitVersion", PrintGitVersion.class, task -> {
            task.setGroup("help");
            task.setDescription("Prints the version derived from Git.");
            task.getVersion().set(version);
        });
        // The consumer opts in after the plugin is applied, so the choice is known only at the end.
        project.afterEvaluate(evaluated -> {
            if (extension.getApplyToProject().get()) {
                evaluated.setVersion(version.get());
            }
        });
    }
}
