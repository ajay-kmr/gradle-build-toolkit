package dev.gradle.toolkit.publishing.containerpublishing;

import com.google.cloud.tools.jib.gradle.ExtensionParameters;
import com.google.cloud.tools.jib.gradle.JibExtension;
import com.google.cloud.tools.jib.gradle.JibPlugin;
import dev.gradle.toolkit.pluginsupport.ContainerImages;
import dev.gradle.toolkit.pluginsupport.LocalConfiguration;
import dev.gradle.toolkit.pluginsupport.Prerequisites;
import org.gradle.api.JavaVersion;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.provider.Provider;
import org.gradle.api.provider.ProviderFactory;
import org.gradle.jvm.toolchain.JavaLanguageVersion;

import java.util.Set;

/**
 * Builds and pushes a container image with Jib.
 */
public final class ContainerPublishingPlugin implements Plugin<Project> {
    private static final Set<String> JIB_TASKS = Set.of("jib", "jibDockerBuild", "jibBuildTar");

    @Override
    public void apply(Project project) {
        // Jib packs the JAR if its containerizingMode is "packaged".
        LocalConfiguration.excludeFromArchives(project);
        Prerequisites.warnWithoutJava(project, "container-publishing");
        ProviderFactory providers = project.getProviders();
        ContainerPublishingExtension extension =
                project.getExtensions().create("containerPublishing", ContainerPublishingExtension.class);
        extension.getAllowPush().convention(false);
        extension.getBaseImage().convention(defaultBaseImage(project));
        extension.getTags().convention(project.provider(
                () -> Set.of(project.getVersion().toString().replace('+', '-'))));
        extension.getUser().convention("10001:10001");
        extension.getUsername().convention(providers.environmentVariable("CONTAINER_REGISTRY_USERNAME"));
        extension.getPassword().convention(providers.environmentVariable("CONTAINER_REGISTRY_PASSWORD"));
        project.getPluginManager().withPlugin("java", plugin -> {
            project.getPluginManager().apply(JibPlugin.class);
            Provider<String> noImage = ContainerImages.missingBecause(project);
            var check = project.getTasks().register("checkContainerPublishing", CheckContainerPublishing.class, task -> {
                task.setDescription("Checks that pushing an image is enabled and configured.");
                task.getImage().set(extension.getImage());
                task.getAllowPush().set(extension.getAllowPush());
                // The task that needs this one says why it is skipped.
                task.onlyIf("the project gets a container image", element -> !noImage.isPresent());
            });
            project.getTasks().named(JIB_TASKS::contains).configureEach(task -> {
                task.notCompatibleWithConfigurationCache("Jib uses the project while it runs");
                ContainerImages.skip(task, noImage);
                if (task.getName().equals("jib")) {
                    task.dependsOn(check);
                }
            });
            project.getTasks().register("publishContainer", task -> {
                task.setGroup("publishing");
                task.setDescription("Builds the container image and pushes it to its registry.");
                task.dependsOn("jib");
            });
            project.afterEvaluate(evaluated -> configureJib(project, extension));
        });
    }

    private static void configureJib(Project project, ContainerPublishingExtension extension) {
        JibExtension jib = project.getExtensions().getByType(JibExtension.class);
        jib.getFrom().setImage(extension.getBaseImage());
        if (extension.getImage().isPresent()) {
            jib.getTo().setImage(extension.getImage());
        }
        jib.getTo().setTags(extension.getTags());
        jib.getContainer().setUser(extension.getUser().get());
        if (extension.getUsername().isPresent() && extension.getPassword().isPresent()) {
            jib.getTo().getAuth().setUsername(extension.getUsername());
            jib.getTo().getAuth().setPassword(extension.getPassword());
        }
        if (!LocalConfiguration.isIncluded(project)) {
            // Added last, it also sees what the extensions of the project add.
            ExtensionParameters filter = new ExtensionParameters();
            filter.setImplementation(LocalConfigurationFilter.class.getName());
            jib.getPluginExtensions().add(filter);
        }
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
