package dev.gradle.toolkit.git.gitversioning;

import org.gradle.api.DefaultTask;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

/**
 * Prints the derived version.
 */
@DisableCachingByDefault(because = "Only prints")
public abstract class PrintGitVersion extends DefaultTask {
    /**
     * The version to print.
     */
    @Input
    public abstract Property<String> getVersion();

    /**
     * Prints the version alone on a line, so scripts can read it with {@code --quiet}.
     */
    @TaskAction
    public void print() {
        getLogger().quiet(getVersion().get());
    }
}
