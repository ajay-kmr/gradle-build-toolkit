package dev.gradle.toolkit.cicd.buildmetadata;

import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Optional;
import org.gradle.work.DisableCachingByDefault;

import java.util.Map;

/**
 * Describes the project.
 */
@DisableCachingByDefault(because = "Writing a small file is faster than loading it from the cache")
public abstract class GenerateProjectMetadata extends MetadataTask {
    /**
     * The description, if there is one.
     */
    @Input
    @Optional
    public abstract Property<String> getProjectDescription();

    @Override
    protected void describe(Map<String, Object> values) {
        if (getProjectDescription().isPresent()) {
            values.put("description", getProjectDescription().get());
        }
    }
}
