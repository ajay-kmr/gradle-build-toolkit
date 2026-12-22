package dev.gradle.toolkit.cicd.cidetection;

import org.gradle.api.DefaultTask;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

/**
 * Prints the CI environment.
 */
@DisableCachingByDefault(because = "Only prints")
public abstract class PrintCiInfo extends DefaultTask {
    /**
     * The CI system.
     */
    @Input
    public abstract Property<String> getProvider();

    /**
     * The build number, if known.
     */
    @Input
    @Optional
    public abstract Property<String> getBuildNumber();

    /**
     * The branch, if known.
     */
    @Input
    @Optional
    public abstract Property<String> getBranch();

    /**
     * Prints one fact per line.
     */
    @TaskAction
    public void print() {
        getLogger().quiet("provider: {}\nbuild number: {}\nbranch: {}", getProvider().get(),
                getBuildNumber().getOrElse("unknown"), getBranch().getOrElse("unknown"));
    }
}
