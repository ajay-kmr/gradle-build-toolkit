package dev.gradle.toolkit.conventions.settings;

import org.gradle.api.provider.MapProperty;
import org.gradle.api.provider.Property;

import java.util.List;

/**
 * Configures what all projects of a build have in common.
 */
public abstract class ToolkitSettingsExtension {
    /**
     * The URL of the organization's Maven repository. Without it, none is added.
     */
    public abstract Property<String> getRepositoryUrl();

    /**
     * Whether to resolve dependencies from Maven Central too.
     */
    public abstract Property<Boolean> getUseMavenCentral();

    /**
     * The BOM that sets dependency versions, as {@code group:name:version}. With it, every Java project uses the BOM and
     * checks that it is followed.
     */
    public abstract Property<String> getBom();

    /**
     * Aliases for all projects: the tasks to run, by alias.
     */
    public abstract MapProperty<String, List<String>> getAliases();

    /**
     * Adds an alias to every project that has at least one of the tasks.
     *
     * @param name  the new name
     * @param tasks the names of the tasks to run, or their paths, starting with a colon
     */
    public void alias(String name, String... tasks) {
        getAliases().put(name, List.of(tasks));
    }
}
