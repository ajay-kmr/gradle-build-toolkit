package dev.gradle.toolkit.dependency.dependencypolicy;

import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.provider.Property;

/**
 * Configures the dependency policy.
 */
public abstract class DependencyPolicyExtension {
    /**
     * The names of the configurations to check.
     */
    public abstract ListProperty<String> getConfigurations();

    /**
     * Banned modules as {@code group:name} or {@code group:name:version}, where {@code *} matches any characters.
     */
    public abstract ListProperty<String> getBannedModules();

    /**
     * Whether versions such as {@code 1.+}, {@code latest.release} or ranges may be requested.
     */
    public abstract Property<Boolean> getAllowDynamicVersions();

    /**
     * Whether snapshot versions may be used.
     */
    public abstract Property<Boolean> getAllowSnapshots();

    /**
     * The BOM that sets dependency versions, as {@code group:name:version}. It is added to every source set.
     */
    public abstract Property<String> getBom();

    /**
     * Why modules may differ from the BOM, by {@code group:name}, where {@code *} matches any characters.
     */
    public abstract MapProperty<String, String> getBomExceptions();

    /**
     * Whether a direct dependency that the BOM does not list fails the check instead of causing a warning.
     */
    public abstract Property<Boolean> getFailOnUnmanaged();
}
