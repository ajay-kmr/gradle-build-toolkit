package dev.gradle.toolkit.container.containersecurity;

import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;

/**
 * Configures the image scan.
 */
public abstract class ContainerSecurityExtension {
    /**
     * The name or path of the Trivy executable.
     */
    public abstract Property<String> getExecutable();

    /**
     * The image to scan, with its tag.
     */
    public abstract Property<String> getImage();

    /**
     * The lowest severity that fails: UNKNOWN, LOW, MEDIUM, HIGH or CRITICAL.
     */
    public abstract Property<String> getFailOnSeverity();

    /**
     * Whether to ignore vulnerabilities without a fix.
     */
    public abstract Property<Boolean> getIgnoreUnfixed();

    /**
     * How long the scan may take, in seconds.
     */
    public abstract Property<Long> getTimeoutSeconds();

    /**
     * The report to write.
     */
    public abstract RegularFileProperty getReportFile();
}
