package dev.gradle.toolkit.publishing.artifactpublishing;

import dev.gradle.toolkit.publishing.mavenpublishing.MavenPublishingPlugin;
import org.gradle.api.GradleException;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.publish.PublishingExtension;
import org.gradle.api.publish.maven.MavenPublication;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Adds extra files to the project's Maven publication.
 */
public final class ArtifactPublishingPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        ArtifactPublishingExtension extension =
                project.getExtensions().create("artifactPublishing", ArtifactPublishingExtension.class);
        extension.getFiles().configureEach(file -> {
            file.getClassifier().convention(file.getName());
            file.getExtension().convention(file.getFile().getLocationOnly().map(value -> {
                String name = value.getAsFile().getName();
                return name.endsWith(".tar.gz") ? "tar.gz" : name.substring(name.lastIndexOf('.') + 1);
            }));
        });
        project.getPluginManager().apply(MavenPublishingPlugin.class);
        project.afterEvaluate(evaluated -> {
            MavenPublication publication = project.getExtensions().getByType(PublishingExtension.class)
                    .getPublications().maybeCreate(MavenPublishingPlugin.PUBLICATION, MavenPublication.class);
            Map<String, String> names = new LinkedHashMap<>();
            for (PublishedFile file : extension.getFiles()) {
                if (!file.getFile().isPresent()) {
                    throw new GradleException("artifactPublishing.files." + file.getName() + " has no file. Set 'file'.");
                }
                String other = names.put(file.getClassifier().get() + "." + file.getExtension().get(), file.getName());
                if (other != null) {
                    throw new GradleException("artifactPublishing files '" + other + "' and '" + file.getName()
                            + "' both use classifier '" + file.getClassifier().get() + "' and extension '"
                            + file.getExtension().get() + "'. Give one a different classifier.");
                }
                publication.artifact(file.getFile(), artifact -> {
                    artifact.setClassifier(file.getClassifier().get());
                    artifact.setExtension(file.getExtension().get());
                });
            }
        });
    }
}
