package dev.gradle.toolkit.quality.codequality;

import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;

/**
 * Configures Checkstyle and PMD.
 */
public abstract class CodeQualityExtension {
    /**
     * A Checkstyle configuration to use instead of the bundled one.
     */
    public abstract RegularFileProperty getCheckstyleConfig();

    /**
     * A PMD rule set to use instead of the bundled one.
     */
    public abstract RegularFileProperty getPmdRuleSet();

    /**
     * The Checkstyle version.
     */
    public abstract Property<String> getCheckstyleVersion();

    /**
     * The PMD version.
     */
    public abstract Property<String> getPmdVersion();

    /**
     * Whether violations fail the build. They are always reported.
     */
    public abstract Property<Boolean> getFailOnViolation();
}
