package dev.gradle.toolkit.quality.licenseheader;

import org.gradle.api.provider.Property;

/**
 * Configures the license header.
 */
public abstract class LicenseHeaderExtension {
    /**
     * The whole header comment. {@code $YEAR} stands for a year or range of years.
     */
    public abstract Property<String> getHeader();
}
