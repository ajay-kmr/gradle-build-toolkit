package dev.gradle.toolkit.dependency.dependencysecurity;

import org.gradle.api.provider.Property;

/**
 * Configures the vulnerability scan.
 */
public abstract class DependencySecurityExtension {
    /**
     * The CVSS score, from 0 to 10, at which the scan fails. A score above 10 never fails.
     */
    public abstract Property<Float> getFailOnCvss();

    /**
     * Whether to update the vulnerability database before scanning.
     */
    public abstract Property<Boolean> getAutoUpdate();

    /**
     * The key for the National Vulnerability Database.
     */
    public abstract Property<String> getNvdApiKey();
}
