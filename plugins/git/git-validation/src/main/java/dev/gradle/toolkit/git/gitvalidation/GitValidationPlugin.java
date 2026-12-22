package dev.gradle.toolkit.git.gitvalidation;

import org.gradle.api.Plugin;
import org.gradle.api.Project;

/**
 * Checks the Git repository against configured rules.
 */
public final class GitValidationPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        GitValidationExtension extension =
                project.getExtensions().create("gitValidation", GitValidationExtension.class);
        extension.getRepositoryDirectory().convention(project.getLayout().getProjectDirectory());
        extension.getRequireCleanWorkingTree().convention(false);
        project.getTasks().register("validateGit", ValidateGit.class, task -> {
            task.setGroup("verification");
            task.setDescription("Checks the branch name, latest commit message and working tree.");
            task.getRepositoryDirectory().set(extension.getRepositoryDirectory());
            task.getBranch().set(extension.getBranch());
            task.getBranchPattern().set(extension.getBranchPattern());
            task.getCommitMessagePattern().set(extension.getCommitMessagePattern());
            task.getRequireCleanWorkingTree().set(extension.getRequireCleanWorkingTree());
        });
    }
}
