package dev.gradle.toolkit.conventions.releasestandard;

import dev.gradle.toolkit.pluginsupport.Prerequisites;
import dev.gradle.toolkit.publishing.mavenpublishing.MavenPublishingPlugin;
import dev.gradle.toolkit.security.artifactsigning.ArtifactSigningPlugin;
import dev.gradle.toolkit.security.buildprovenance.BuildProvenanceExtension;
import dev.gradle.toolkit.security.buildprovenance.BuildProvenancePlugin;
import dev.gradle.toolkit.security.sbomgeneration.SbomGenerationExtension;
import dev.gradle.toolkit.security.sbomgeneration.SbomGenerationPlugin;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.publish.PublishingExtension;
import org.gradle.api.publish.maven.MavenPublication;

import java.util.List;

/**
 * The standard setup for releasing a Java project: publishing, signing, SBOM and provenance.
 */
public final class ReleaseStandardPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        Prerequisites.warnWithoutJava(project, "release-standard", "sets up nothing to publish");
        List.of(MavenPublishingPlugin.class, ArtifactSigningPlugin.class, SbomGenerationPlugin.class,
                BuildProvenancePlugin.class).forEach(project.getPluginManager()::apply);
        project.getPluginManager().withPlugin("java", java -> {
            publish(project, project.getExtensions().getByType(SbomGenerationExtension.class).getOutputFile(),
                    "cyclonedx", "generateSbom");
            publish(project, project.getExtensions().getByType(BuildProvenanceExtension.class).getOutputFile(),
                    "provenance", "generateProvenance");
            project.getTasks().register("prepareRelease", task -> {
                task.setGroup("release");
                task.setDescription("Builds and checks everything a release consists of, without publishing it.");
                task.dependsOn("build", "generateSbom", "generateProvenance");
            });
        });
    }

    /**
     * Publishes a generated file next to the JAR, so that it is signed with it and found by its classifier.
     */
    private static void publish(Project project, RegularFileProperty file, String classifier, String task) {
        project.getExtensions().getByType(PublishingExtension.class).getPublications()
                .named(MavenPublishingPlugin.PUBLICATION, MavenPublication.class,
                        publication -> publication.artifact(file, artifact -> {
                            artifact.setClassifier(classifier);
                            artifact.setExtension("json");
                            artifact.builtBy(project.getTasks().named(task));
                        }));
    }
}
