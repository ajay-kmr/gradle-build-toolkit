package dev.gradle.toolkit.cicd.buildmetadata;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.tasks.bundling.AbstractArchiveTask;

/**
 * Describes a project, its build, its artifacts and its deployment in JSON files.
 */
public final class BuildMetadataPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        BuildMetadataExtension extension =
                project.getExtensions().create("buildMetadata", BuildMetadataExtension.class);
        extension.getOutputDirectory().convention(project.getLayout().getBuildDirectory().dir("metadata"));
        extension.getBuild().getIncludeTime().convention(false);
        extension.getDeployment().getEnvironment().convention(
                project.getProviders().gradleProperty("deploymentEnvironment"));
        extension.getArtifacts().getFiles().convention(project.getTasks().withType(AbstractArchiveTask.class));

        DirectoryProperty output = extension.getOutputDirectory();
        project.getTasks().withType(MetadataTask.class).configureEach(task -> {
            task.setGroup("build");
            task.getProjectGroup().set(project.provider(() -> project.getGroup().toString()));
            task.getProjectName().set(project.getName());
            task.getProjectVersion().set(project.provider(() -> project.getVersion().toString()));
            task.getAttributes().putAll(extension.getAttributes());
        });
        project.getTasks().register("generateProjectMetadata", GenerateProjectMetadata.class, task -> {
            task.setDescription("Writes the project's coordinates and description to a JSON file.");
            task.getProjectDescription().set(project.provider(project::getDescription));
            task.getOutputFile().set(output.file("project.json"));
        });
        project.getTasks().register("generateBuildInfo", GenerateBuildInfo.class, task -> {
            task.setDescription("Writes project, Java and Gradle details to a JSON file.");
            task.getGradleVersion().set(project.getGradle().getGradleVersion());
            task.getJavaVersion().set(project.getProviders().systemProperty("java.version"));
            task.getJavaVendor().set(project.getProviders().systemProperty("java.vendor"));
            task.getIncludeTime().set(extension.getBuild().getIncludeTime());
            task.getAttributes().putAll(extension.getBuild().getAttributes());
            task.getOutputFile().set(output.file("build.json"));
        });
        project.getTasks().register("generateDeploymentMetadata", GenerateDeploymentMetadata.class, task -> {
            task.setDescription("Writes a deployment descriptor to a JSON file.");
            task.getEnvironment().set(extension.getDeployment().getEnvironment());
            task.getAttributes().putAll(extension.getDeployment().getAttributes());
            task.getOutputFile().set(output.file("deployment.json"));
        });
        project.getTasks().register("generateArtifactMetadata", GenerateArtifactMetadata.class, task -> {
            task.setGroup("build");
            task.setDescription("Writes the name, size and SHA-256 of each built archive to a JSON file.");
            task.getArtifacts().from(extension.getArtifacts().getFiles());
            task.getOutputFile().set(output.file("artifacts.json"));
        });
    }
}
