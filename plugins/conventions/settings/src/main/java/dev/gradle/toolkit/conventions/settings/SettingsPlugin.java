package dev.gradle.toolkit.conventions.settings;

import dev.gradle.toolkit.build.taskaliases.TaskAliasesExtension;
import dev.gradle.toolkit.build.taskaliases.TaskAliasesPlugin;
import dev.gradle.toolkit.dependency.dependencypolicy.DependencyPolicyExtension;
import dev.gradle.toolkit.dependency.dependencypolicy.DependencyPolicyPlugin;
import org.gradle.api.Plugin;
import org.gradle.api.artifacts.dsl.RepositoryHandler;
import org.gradle.api.artifacts.repositories.PasswordCredentials;
import org.gradle.api.initialization.Settings;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Gives every toolkit plugin in a build the version of this plugin, and sets the repositories, the BOM and the
 * task aliases for all projects. Apply it in the settings script.
 */
public final class SettingsPlugin implements Plugin<Settings> {
    @Override
    public void apply(Settings settings) {
        ToolkitSettingsExtension extension =
                settings.getExtensions().create("toolkitSettings", ToolkitSettingsExtension.class);
        extension.getRepositoryUrl().convention(settings.getProviders().gradleProperty("toolkitRepositoryUrl"));
        extension.getUseMavenCentral().convention(true);
        alignPluginVersions(settings);
        extension.getBom().convention(settings.getProviders().gradleProperty("toolkitBom"));
        settings.getGradle().settingsEvaluated(evaluated -> {
            addRepositories(evaluated, extension);
            if (extension.getBom().isPresent()) {
                enforceBom(evaluated, extension.getBom().get());
            }
            if (!extension.getAliases().get().isEmpty()) {
                shareAliases(evaluated, new LinkedHashMap<>(extension.getAliases().get()));
            }
        });
    }

    private static void alignPluginVersions(Settings settings) {
        Properties toolkit = toolkitProperties();
        String group = toolkit.getProperty("group");
        String version = toolkit.getProperty("version");
        settings.getPluginManagement().getResolutionStrategy().eachPlugin(details -> {
            if (group.equals(details.getRequested().getId().getNamespace())
                    && details.getRequested().getVersion() == null) {
                details.useVersion(version);
            }
        });
    }

    private static void enforceBom(Settings settings, String bom) {
        settings.getGradle().getLifecycle().beforeProject(
                project -> project.getPluginManager().withPlugin("java", plugin -> {
                    project.getPluginManager().apply(DependencyPolicyPlugin.class);
                    project.getExtensions().getByType(DependencyPolicyExtension.class).getBom().convention(bom);
                }));
    }

    private static void shareAliases(Settings settings, Map<String, List<String>> aliases) {
        settings.getGradle().getLifecycle().beforeProject(project -> {
            project.getPluginManager().apply(TaskAliasesPlugin.class);
            project.getExtensions().getByType(TaskAliasesExtension.class).getSharedAliases().putAll(aliases);
        });
    }

    private static void addRepositories(Settings settings, ToolkitSettingsExtension extension) {
        RepositoryHandler repositories = settings.getDependencyResolutionManagement().getRepositories();
        if (extension.getRepositoryUrl().isPresent()) {
            repositories.maven(repository -> {
                repository.setName("internal");
                repository.setUrl(extension.getRepositoryUrl().get());
                // The same properties as maven-publishing uses. Many repositories allow reading without them.
                if (settings.getProviders().gradleProperty("internalUsername").isPresent()) {
                    repository.credentials(PasswordCredentials.class);
                }
            });
        }
        if (extension.getUseMavenCentral().get()) {
            repositories.mavenCentral();
        }
    }

    private static Properties toolkitProperties() {
        Properties properties = new Properties();
        try (InputStream input = SettingsPlugin.class.getResourceAsStream("toolkit.properties")) {
            properties.load(input);
            return properties;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
