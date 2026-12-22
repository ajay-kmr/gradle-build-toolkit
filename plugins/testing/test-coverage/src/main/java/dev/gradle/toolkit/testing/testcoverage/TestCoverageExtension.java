package dev.gradle.toolkit.testing.testcoverage;

import org.gradle.api.provider.Property;

import java.math.BigDecimal;

/**
 * Configures test coverage.
 */
public abstract class TestCoverageExtension {
    /**
     * The least share of lines to cover, from 0 to 1. Nothing is enforced without it.
     */
    public abstract Property<BigDecimal> getMinimumLineCoverage();

    /**
     * The JaCoCo version.
     */
    public abstract Property<String> getJacocoVersion();
}
