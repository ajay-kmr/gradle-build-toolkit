package dev.gradle.toolkit.cicd.buildmetadata;

import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.work.DisableCachingByDefault;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Describes the build.
 */
@DisableCachingByDefault(because = "Writing a small file is faster than loading it from the cache")
public abstract class GenerateBuildInfo extends MetadataTask {
    /**
     * The Gradle version.
     */
    @Input
    public abstract Property<String> getGradleVersion();

    /**
     * The version of the Java that runs Gradle.
     */
    @Input
    public abstract Property<String> getJavaVersion();

    /**
     * The vendor of the Java that runs Gradle.
     */
    @Input
    public abstract Property<String> getJavaVendor();

    /**
     * Whether to record the build time.
     */
    @Input
    public abstract Property<Boolean> getIncludeTime();

    /**
     * Runs every time if the build time is recorded.
     */
    public GenerateBuildInfo() {
        getOutputs().upToDateWhen(task -> !((GenerateBuildInfo) task).getIncludeTime().get());
    }

    @Override
    protected void describe(Map<String, Object> values) {
        Map<String, Object> java = new LinkedHashMap<>();
        java.put("version", getJavaVersion().get());
        java.put("vendor", getJavaVendor().get());
        values.put("gradle", Map.of("version", getGradleVersion().get()));
        values.put("java", java);
        if (getIncludeTime().get()) {
            values.put("time", Instant.now().truncatedTo(ChronoUnit.SECONDS).toString());
        }
    }
}
