package dev.gradle.toolkit.container.dockerconventions;

import dev.gradle.toolkit.pluginsupport.ContainerImages;
import dev.gradle.toolkit.pluginsupport.LocalConfiguration;
import org.gradle.api.JavaVersion;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.file.RegularFile;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.bundling.AbstractArchiveTask;
import org.gradle.jvm.toolchain.JavaLanguageVersion;

import java.util.List;

/**
 * Builds a container image with Docker.
 */
public final class DockerConventionsPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        LocalConfiguration.excludeFromArchives(project);
        DockerConventionsExtension extension =
                project.getExtensions().create("dockerConventions", DockerConventionsExtension.class);
        extension.getExecutable().convention("docker");
        extension.getImageName().convention(project.getName().toLowerCase(java.util.Locale.ROOT));
        extension.getTags().convention(project.provider(
                () -> List.of(project.getVersion().toString().replace('+', '-'))));
        extension.getBaseImage().convention(defaultBaseImage(project));
        extension.getContextDirectory().convention(project.getLayout().getProjectDirectory());
        extension.getTimeoutSeconds().convention(1800L);
        extension.getLabels().put("org.opencontainers.image.title", project.getName());
        extension.getLabels().put("org.opencontainers.image.version",
                project.provider(() -> project.getVersion().toString()));
        Provider<String> noImage = ContainerImages.missingBecause(project);
        project.getPluginManager().withPlugin("java",
                plugin -> extension.getJar().convention(applicationJar(project, noImage, "jar")));
        project.getPluginManager().withPlugin("org.springframework.boot",
                plugin -> extension.getJar().convention(applicationJar(project, noImage, "bootJar")));
        // A JAR that the project chose itself is used in any case.
        Provider<String> noJar = project.provider(
                () -> noImage.isPresent() && !extension.getJar().isPresent() ? noImage.get() : null);

        var prepare = project.getTasks().register("prepareDockerContext", PrepareDockerContext.class, task -> {
            task.setDescription("Creates a Dockerfile and context for the application JAR.");
            task.getJar().set(extension.getJar());
            task.getBaseImage().set(extension.getBaseImage());
            task.getOutputDirectory().set(project.getLayout().getBuildDirectory().dir("docker"));
            ContainerImages.skip(task, noJar);
        });
        project.getTasks().register("dockerBuild", DockerBuild.class, task -> {
            task.setGroup("build");
            task.setDescription("Builds the container image.");
            task.getExecutable().set(extension.getExecutable());
            task.getImageName().set(extension.getImageName());
            task.getTags().set(extension.getTags());
            task.getLabels().set(extension.getLabels());
            task.getTimeoutSeconds().set(extension.getTimeoutSeconds());
            // Without a Dockerfile of its own, the project uses the generated one.
            if (extension.getDockerfile().isPresent()) {
                task.getDockerfile().set(extension.getDockerfile());
                task.getContextDirectory().set(extension.getContextDirectory());
            } else {
                ContainerImages.skip(task, noJar);
                // The context is not a tracked input, so it does not bring its task along.
                task.dependsOn(prepare);
                task.getContextDirectory().set(prepare.flatMap(PrepareDockerContext::getOutputDirectory));
                task.getDockerfile().set(task.getContextDirectory().file("Dockerfile"));
            }
        });
    }

    private static Provider<RegularFile> applicationJar(Project project, Provider<String> noImage, String task) {
        return project.provider(() -> !noImage.isPresent()).flatMap(image -> image
                ? project.getTasks().named(task, AbstractArchiveTask.class).flatMap(AbstractArchiveTask::getArchiveFile)
                : project.getObjects().fileProperty());
    }

    /**
     * Returns an image with the Java version that the project is built for: its toolchain, or else the Java that runs Gradle.
     */
    private static Provider<String> defaultBaseImage(Project project) {
        return project.provider(() -> {
                    JavaPluginExtension java = project.getExtensions().findByType(JavaPluginExtension.class);
                    return java == null ? null : java.getToolchain().getLanguageVersion().getOrNull();
                }).map(JavaLanguageVersion::toString).orElse(JavaVersion.current().getMajorVersion())
                .map(version -> "eclipse-temurin:" + version + "-jre");
    }
}
