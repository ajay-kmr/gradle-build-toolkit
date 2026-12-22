package dev.gradle.toolkit.git.gitmetadata;

import org.gradle.api.Plugin;
import org.gradle.api.Project;

/**
 * Provides Git repository metadata as lazy values and as a file.
 */
public final class GitMetadataPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        GitMetadataExtension extension = project.getExtensions().create("gitMetadata", GitMetadataExtension.class);
        extension.getRepositoryDirectory().convention(project.getLayout().getProjectDirectory());
        extension.getOutputFile().convention(project.getLayout().getBuildDirectory().file("git/git.properties"));
        project.getTasks().register("gitMetadata", WriteGitMetadata.class, task -> {
            task.setGroup("build");
            task.setDescription("Writes Git repository metadata to a properties file.");
            task.getMetadata().set(extension.getMetadata());
            task.getOutputFile().set(extension.getOutputFile());
        });
    }
}
