package dev.gradle.toolkit.git.gitchangelog;

import org.gradle.api.Plugin;
import org.gradle.api.Project;

/**
 * Generates a Markdown changelog from commits.
 */
public final class GitChangelogPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        GitChangelogExtension extension = project.getExtensions().create("gitChangelog", GitChangelogExtension.class);
        extension.getRepositoryDirectory().convention(project.getLayout().getProjectDirectory());
        extension.getTagPrefix().convention("v");
        extension.getTo().convention("HEAD");
        extension.getTitle().convention("Changelog");
        extension.getOutputFile().convention(project.getLayout().getBuildDirectory().file("changelog/CHANGELOG.md"));
        project.getTasks().register("generateChangelog", GenerateChangelog.class, task -> {
            task.setGroup("documentation");
            task.setDescription("Generates a Markdown changelog from Git commits.");
            task.getRepositoryDirectory().set(extension.getRepositoryDirectory());
            task.getTagPrefix().set(extension.getTagPrefix());
            task.getFrom().set(extension.getFrom());
            task.getTo().set(extension.getTo());
            task.getTitle().set(extension.getTitle());
            task.getOutputFile().set(extension.getOutputFile());
        });
    }
}
