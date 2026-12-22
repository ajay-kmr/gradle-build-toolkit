package dev.gradle.toolkit.quality.documentationcheck;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.tasks.TaskProvider;

import java.util.List;

/**
 * Checks that documents exist and their local links work.
 */
public final class DocumentationCheckPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        DocumentationCheckExtension extension =
                project.getExtensions().create("documentationCheck", DocumentationCheckExtension.class);
        extension.getRequiredDocuments().convention(List.of("README.md"));
        extension.getDocuments().convention(project.fileTree(project.getLayout().getProjectDirectory(),
                tree -> tree.include("*.md", "docs/**/*.md")));
        TaskProvider<CheckDocumentation> check =
                project.getTasks().register("checkDocumentation", CheckDocumentation.class, task -> {
                    task.setGroup("verification");
                    task.setDescription("Checks required documents and local Markdown links.");
                    task.getBaseDirectory().set(project.getLayout().getProjectDirectory());
                    task.getRequiredDocuments().set(extension.getRequiredDocuments());
                    task.getDocuments().from(extension.getDocuments());
                });
        project.getPluginManager().withPlugin("lifecycle-base",
                plugin -> project.getTasks().named("check", task -> task.dependsOn(check)));
    }
}
