package dev.gradle.toolkit.publishing.helmpublishing;

import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;

/**
 * Configures Helm publishing.
 */
public abstract class HelmPublishingExtension {
    /**
     * The name or path of the Helm executable.
     */
    public abstract Property<String> getExecutable();

    /**
     * The chart directory.
     */
    public abstract DirectoryProperty getChartDirectory();

    /**
     * The chart version, instead of the one in {@code Chart.yaml}.
     */
    public abstract Property<String> getChartVersion();

    /**
     * The application version, instead of the one in {@code Chart.yaml}.
     */
    public abstract Property<String> getAppVersion();

    /**
     * The OCI registry, such as {@code oci://registry.example.com/charts}.
     */
    public abstract Property<String> getRegistry();

    /**
     * Whether charts may be pushed.
     */
    public abstract Property<Boolean> getAllowPush();

    /**
     * How long each Helm command may take, in seconds.
     */
    public abstract Property<Long> getTimeoutSeconds();
}
