package dev.gradle.toolkit.documentation.readmegenerator;

import org.gradle.api.Plugin;
import org.gradle.api.Project;

/**
 * Generates a README from a template.
 */
public final class ReadmeGeneratorPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        ReadmeGeneratorExtension extension =
                project.getExtensions().create("readmeGenerator", ReadmeGeneratorExtension.class);
        extension.getTemplate().convention(project.getLayout().getProjectDirectory().file("README.template.md"));
        extension.getValues().put("project.name", project.getName());
        extension.getValues().put("project.group", project.provider(() -> project.getGroup().toString()));
        extension.getValues().put("project.version", project.provider(() -> project.getVersion().toString()));
        extension.getValues().put("project.description",
                project.provider(() -> project.getDescription() == null ? "" : project.getDescription()));
        var generate = project.getTasks().register("generateReadme", GenerateReadme.class, task -> {
            task.setGroup("documentation");
            task.setDescription("Generates a README in the build directory.");
            task.getTemplate().set(extension.getTemplate());
            task.getValues().set(extension.getValues());
            task.getOutputFile().set(project.getLayout().getBuildDirectory().file("readme/README.md"));
        });
        project.getTasks().register("updateReadme", UpdateReadme.class, task -> {
            task.setGroup("documentation");
            task.setDescription("Replaces the project's README with the generated one.");
            task.getSource().set(generate.flatMap(GenerateReadme::getOutputFile));
            task.getReadme().set(project.getLayout().getProjectDirectory().file("README.md"));
        });
    }
}
