package dev.gradle.toolkit.security.secretdetection;

import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;

/**
 * Configures secret detection.
 */
public abstract class SecretDetectionExtension {
    /**
     * The name or path of the Gitleaks executable.
     */
    public abstract Property<String> getExecutable();

    /**
     * The directory to scan.
     */
    public abstract DirectoryProperty getSourceDirectory();

    /**
     * Whether to scan the Git history instead of the current files.
     */
    public abstract Property<Boolean> getScanHistory();

    /**
     * A Gitleaks configuration.
     */
    public abstract RegularFileProperty getConfigFile();

    /**
     * How long the scan may take, in seconds.
     */
    public abstract Property<Long> getTimeoutSeconds();

    /**
     * The report to write.
     */
    public abstract RegularFileProperty getReportFile();
}
