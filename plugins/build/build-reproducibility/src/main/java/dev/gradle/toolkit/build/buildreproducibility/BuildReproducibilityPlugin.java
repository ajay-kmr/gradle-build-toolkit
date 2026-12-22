package dev.gradle.toolkit.build.buildreproducibility;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.tasks.bundling.AbstractArchiveTask;

/**
 * Makes archives independent of file order, times and the machine's default permissions.
 */
public final class BuildReproducibilityPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        project.getTasks().withType(AbstractArchiveTask.class).configureEach(task -> {
            task.setPreserveFileTimestamps(false);
            task.setReproducibleFileOrder(true);
            // By default Gradle drops the executable bit of every file before eachFile sees it.
            task.useFileSystemPermissions();
            task.dirPermissions(permissions -> permissions.unix("0755"));
            // Keep what is executable, such as start scripts, but ignore differences in group and other access.
            task.eachFile(file -> {
                boolean executable = file.getPermissions().getUser().getExecute();
                file.permissions(permissions -> permissions.unix(executable ? "0755" : "0644"));
            });
        });
    }
}
