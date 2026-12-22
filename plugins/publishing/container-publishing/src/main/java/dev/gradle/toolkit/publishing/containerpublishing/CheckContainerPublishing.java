package dev.gradle.toolkit.publishing.containerpublishing;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

/**
 * Stops a push that is not enabled.
 */
@DisableCachingByDefault(because = "Only checks configuration")
public abstract class CheckContainerPublishing extends DefaultTask {
    /**
     * The image name.
     */
    @Input
    @Optional
    public abstract Property<String> getImage();

    /**
     * Whether images may be pushed.
     */
    @Input
    public abstract Property<Boolean> getAllowPush();

    /**
     * Checks the configuration.
     */
    @TaskAction
    public void check() {
        if (!getAllowPush().get()) {
            throw new GradleException("Pushing images is not enabled. Set containerPublishing.allowPush to true.");
        }
        if (!getImage().isPresent()) {
            throw new GradleException("No image is configured. Set containerPublishing.image, "
                    + "for example to registry.example.com/team/app.");
        }
    }
}
