package dev.gradle.toolkit.dependency.licensecompliance;

import org.gradle.api.provider.ListProperty;

/**
 * Configures license compliance.
 */
public abstract class LicenseComplianceExtension {
    /**
     * Names of allowed licenses, as regular expressions. Without any, licenses are only reported.
     */
    public abstract ListProperty<String> getAllowedLicenses();
}
