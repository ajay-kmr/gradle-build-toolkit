package dev.gradle.toolkit.publishing.mavenpublishing;

import dev.gradle.toolkit.pluginsupport.LocalConfiguration;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.artifacts.repositories.PasswordCredentials;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.provider.Property;
import org.gradle.api.provider.Provider;
import org.gradle.api.publish.PublishingExtension;
import org.gradle.api.publish.maven.MavenPom;
import org.gradle.api.publish.maven.MavenPublication;
import org.gradle.api.publish.maven.plugins.MavenPublishPlugin;
import org.gradle.api.publish.maven.tasks.AbstractPublishToMaven;
import org.gradle.plugins.signing.Sign;

import java.util.List;
import java.util.stream.Stream;

/**
 * Publishes a Java project to a Maven repository.
 */
public final class MavenPublishingPlugin implements Plugin<Project> {
    /**
     * The name of the publication.
     */
    public static final String PUBLICATION = "maven";
    private static final String GRADLE_PLUGIN_PUBLICATION = "pluginMaven";

    @Override
    public void apply(Project project) {
        MavenPublishingExtension extension =
                project.getExtensions().create("mavenPublishing", MavenPublishingExtension.class);
        extension.getRepositoryUrl().convention(project.getProviders().gradleProperty("mavenRepositoryUrl"));
        extension.getSnapshotRepositoryUrl().convention(
                project.getProviders().gradleProperty("mavenSnapshotRepositoryUrl"));
        extension.getIncludeJavadoc().convention(true);
        // As Gradle properties, values that a whole organization shares can be set once for all modules.
        extension.getProjectUrl().convention(project.getProviders().gradleProperty("pomProjectUrl"));
        extension.getLicenseName().convention(project.getProviders().gradleProperty("pomLicenseName"));
        extension.getLicenseUrl().convention(project.getProviders().gradleProperty("pomLicenseUrl"));
        extension.getScmUrl().convention(project.getProviders().gradleProperty("pomScmUrl"));
        extension.getDevelopers().configureEach(developer -> developer.getFullName().convention(developer.getName()));
        LocalConfiguration.excludeFromArchives(project);
        project.getPluginManager().apply(MavenPublishPlugin.class);
        PublishingExtension publishing = project.getExtensions().getByType(PublishingExtension.class);
        project.getPluginManager().withPlugin("java", plugin -> {
            project.getExtensions().getByType(JavaPluginExtension.class).withSourcesJar();
            publishing.getPublications().maybeCreate(PUBLICATION, MavenPublication.class)
                    .from(project.getComponents().getByName("java"));
        });
        project.getPluginManager().withPlugin("java-gradle-plugin", plugin -> publishPluginOnce(project, publishing));
        // The version decides between the release and snapshot repository, and is set by the build script.
        project.afterEvaluate(evaluated -> {
            if (extension.getIncludeJavadoc().get()) {
                project.getPluginManager().withPlugin("java",
                        plugin -> project.getExtensions().getByType(JavaPluginExtension.class).withJavadocJar());
            }
            publishing.getPublications().withType(MavenPublication.class)
                    .configureEach(publication -> describe(project, publication.getPom(), extension));
            boolean snapshot = project.getVersion().toString().endsWith("-SNAPSHOT");
            Property<String> url = snapshot && extension.getSnapshotRepositoryUrl().isPresent()
                    ? extension.getSnapshotRepositoryUrl() : extension.getRepositoryUrl();
            if (url.isPresent()) {
                addRepository(project, publishing, url.get());
            }
        });
    }

    /**
     * Gradle adds a publication of its own for a project with a Gradle plugin. It has the same content as ours, but not what
     * was added to ours, so only ours is uploaded. The markers that lead from a plugin ID to the plugin fit both.
     */
    private static void publishPluginOnce(Project project, PublishingExtension publishing) {
        Provider<Boolean> duplicate = project.provider(() -> coordinates(publishing, PUBLICATION)
                .equals(coordinates(publishing, GRADLE_PLUGIN_PUBLICATION)));
        String reason = "the publication '" + PUBLICATION + "' does not have the same coordinates";
        project.getTasks().withType(AbstractPublishToMaven.class)
                .named(name -> name.startsWith("publishPluginMavenPublicationTo"))
                .configureEach(task -> task.onlyIf(reason, element -> !duplicate.get()));
        // Both publications contain the same JAR, so their signatures are the same files as well.
        project.getTasks().withType(Sign.class).named("signPluginMavenPublication"::equals).configureEach(task -> {
            task.onlyIf(reason, element -> !duplicate.get());
            task.mustRunAfter(project.getTasks().named("signMavenPublication"::equals));
        });
        project.getTasks().withType(AbstractPublishToMaven.class)
                .configureEach(task -> task.mustRunAfter(project.getTasks().withType(Sign.class)));
    }

    private static List<String> coordinates(PublishingExtension publishing, String name) {
        return publishing.getPublications().withType(MavenPublication.class).matching(p -> p.getName().equals(name)).stream()
                .flatMap(p -> Stream.of(p.getGroupId(), p.getArtifactId(), p.getVersion())).toList();
    }

    /**
     * Fills in the POM. Each element is added only if it has a value, because an empty one would be invalid.
     */
    private static void describe(Project project, MavenPom pom, MavenPublishingExtension extension) {
        pom.getName().convention(project.getName());
        pom.getDescription().convention(project.provider(project::getDescription));
        pom.getUrl().convention(extension.getProjectUrl().orElse(extension.getScmUrl()));
        if (extension.getLicenseName().isPresent()) {
            pom.licenses(licenses -> licenses.license(license -> {
                license.getName().set(extension.getLicenseName());
                license.getUrl().set(extension.getLicenseUrl());
            }));
        }
        if (!extension.getDevelopers().isEmpty()) {
            pom.developers(developers -> extension.getDevelopers().forEach(
                    configured -> developers.developer(developer -> {
                        developer.getId().set(configured.getName());
                        developer.getName().set(configured.getFullName());
                        developer.getEmail().set(configured.getEmail());
                    })));
        }
        if (extension.getScmUrl().isPresent()) {
            pom.scm(scm -> {
                scm.getUrl().set(extension.getScmUrl());
                scm.getConnection().set(extension.getScmUrl().map(url -> "scm:git:" + url));
            });
        }
    }

    private static void addRepository(Project project, PublishingExtension publishing, String url) {
        publishing.getRepositories().maven(repository -> {
            repository.setName("internal");
            repository.setUrl(project.uri(url));
            if (!"file".equals(repository.getUrl().getScheme())) {
                // Gradle reads internalUsername and internalPassword, and names them if they are missing.
                repository.credentials(PasswordCredentials.class);
            }
        });
    }
}
