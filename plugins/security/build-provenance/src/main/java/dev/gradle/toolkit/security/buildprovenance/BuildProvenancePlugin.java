package dev.gradle.toolkit.security.buildprovenance;

import dev.gradle.toolkit.cicd.cidetection.CiEnvironmentSource;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.tasks.bundling.AbstractArchiveTask;

/**
 * Writes an unsigned provenance statement for built artifacts.
 */
public final class BuildProvenancePlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        BuildProvenanceExtension extension =
                project.getExtensions().create("buildProvenance", BuildProvenanceExtension.class);
        extension.getArtifacts().convention(project.getTasks().withType(AbstractArchiveTask.class));
        extension.getBuilderId().convention(CiEnvironmentSource.detect(project.getProviders())
                .map(environment -> "urn:gradle-build-toolkit:builder:" + environment.provider().name().toLowerCase()));
        extension.getRepositoryDirectory().convention(project.getLayout().getProjectDirectory());
        extension.getOutputFile().convention(
                project.getLayout().getBuildDirectory().file("provenance/provenance.intoto.json"));
        project.getTasks().register("generateProvenance", GenerateProvenance.class, task -> {
            task.setGroup("build");
            task.setDescription("Writes an unsigned SLSA provenance statement for the built artifacts.");
            task.getArtifacts().from(extension.getArtifacts());
            task.getBuilderId().set(extension.getBuilderId());
            task.getGradleVersion().set(project.getGradle().getGradleVersion());
            task.getRepositoryDirectory().set(extension.getRepositoryDirectory());
            task.getOutputFile().set(extension.getOutputFile());
        });
    }
}
