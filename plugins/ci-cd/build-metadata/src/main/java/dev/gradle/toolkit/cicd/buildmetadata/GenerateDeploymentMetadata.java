package dev.gradle.toolkit.cicd.buildmetadata;

import org.gradle.api.GradleException;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Optional;
import org.gradle.work.DisableCachingByDefault;

import java.util.Map;

/**
 * Describes a deployment. It does not deploy anything.
 */
@DisableCachingByDefault(because = "Writing a small file is faster than loading it from the cache")
public abstract class GenerateDeploymentMetadata extends MetadataTask {
    /**
     * The target environment.
     */
    @Input
    @Optional
    public abstract Property<String> getEnvironment();

    @Override
    protected void describe(Map<String, Object> values) {
        if (getEnvironment().getOrElse("").isBlank()) {
            throw new GradleException("No target environment is set. Set buildMetadata.deployment.environment or "
                    + "use -PdeploymentEnvironment=<name>.");
        }
        values.put("environment", getEnvironment().get());
    }
}
