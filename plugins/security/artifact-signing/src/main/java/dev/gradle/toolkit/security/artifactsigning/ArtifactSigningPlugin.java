package dev.gradle.toolkit.security.artifactsigning;

import org.gradle.api.GradleException;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.publish.PublishingExtension;
import org.gradle.plugins.signing.Sign;
import org.gradle.plugins.signing.SigningExtension;
import org.gradle.plugins.signing.SigningPlugin;

/**
 * Signs publications when the consumer opts in.
 */
public final class ArtifactSigningPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        ArtifactSigningExtension extension =
                project.getExtensions().create("artifactSigning", ArtifactSigningExtension.class);
        extension.getEnabled().convention(false);
        extension.getUseGpgCommand().convention(false);
        extension.getKey().convention(project.getProviders().gradleProperty("signingKey"));
        extension.getPassword().convention(project.getProviders().gradleProperty("signingPassword"));
        project.afterEvaluate(evaluated -> {
            if (!extension.getEnabled().get()) {
                return;
            }
            if (!project.getPluginManager().hasPlugin("maven-publish")) {
                throw new GradleException("artifactSigning.enabled is true, but " + project + " publishes nothing that could "
                        + "be signed. Apply the maven-publishing plugin or maven-publish, or disable signing here.");
            }
            configure(project, extension);
        });
    }

    private static void configure(Project project, ArtifactSigningExtension extension) {
        project.getPluginManager().apply(SigningPlugin.class);
        SigningExtension signing = project.getExtensions().getByType(SigningExtension.class);
        if (extension.getUseGpgCommand().get()) {
            signing.useGpgCmd();
        } else if (extension.getKey().isPresent()) {
            signing.useInMemoryPgpKeys(extension.getKey().get(), extension.getPassword().getOrElse(""));
        } else {
            // Fail only when something is signed, so that other tasks still work without the key.
            project.getTasks().withType(Sign.class).configureEach(task -> task.doFirst(t -> missingKey()));
        }
        signing.sign(project.getExtensions().getByType(PublishingExtension.class).getPublications());
    }

    private static void missingKey() {
        throw new GradleException("Signing is enabled but there is no key. Provide the Gradle properties signingKey and "
                + "signingPassword, for example as ORG_GRADLE_PROJECT_signingKey, or set artifactSigning.useGpgCommand.");
    }
}
