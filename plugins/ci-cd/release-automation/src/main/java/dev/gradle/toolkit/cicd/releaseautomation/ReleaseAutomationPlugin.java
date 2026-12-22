package dev.gradle.toolkit.cicd.releaseautomation;

import org.gradle.api.Plugin;
import org.gradle.api.Project;

/**
 * Checks that a release can be made and tags it on request.
 */
public final class ReleaseAutomationPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        ReleaseAutomationExtension extension =
                project.getExtensions().create("releaseAutomation", ReleaseAutomationExtension.class);
        extension.getRepositoryDirectory().convention(project.getLayout().getProjectDirectory());
        extension.getVersion().convention(project.provider(() -> project.getVersion().toString()));
        extension.getTagPrefix().convention("v");
        extension.getAllowTagging().convention(false);
        project.getTasks().withType(AbstractReleaseTask.class).configureEach(task -> {
            task.setGroup("release");
            task.getRepositoryDirectory().set(extension.getRepositoryDirectory());
            task.getReleaseVersion().set(extension.getVersion());
            task.getTagPrefix().set(extension.getTagPrefix());
            task.getReleaseBranchPattern().set(extension.getReleaseBranchPattern());
        });
        project.getTasks().register("releaseCheck", ReleaseCheck.class,
                task -> task.setDescription("Checks that the current commit can be released. Changes nothing."));
        project.getTasks().register("createReleaseTag", CreateReleaseTag.class, task -> {
            task.setDescription("Creates an annotated release tag without pushing it.");
            task.getAllowTagging().set(extension.getAllowTagging());
        });
    }
}
