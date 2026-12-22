package dev.gradle.toolkit.build.buildcache;

import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;

/**
 * Configures the build cache.
 */
public abstract class BuildCacheExtension {
    /**
     * Whether to use the local cache.
     */
    public abstract Property<Boolean> getLocalEnabled();

    /**
     * The directory of the local cache. By default, Gradle chooses it.
     */
    public abstract DirectoryProperty getLocalDirectory();

    /**
     * The URL of an HTTP build cache. Without it, there is no remote cache.
     */
    public abstract Property<String> getRemoteUrl();

    /**
     * Whether CI builds store results in the remote cache. Other builds never do.
     */
    public abstract Property<Boolean> getPushFromCi();

    /**
     * The user name for the remote cache.
     */
    public abstract Property<String> getUsername();

    /**
     * The password for the remote cache.
     */
    public abstract Property<String> getPassword();
}
