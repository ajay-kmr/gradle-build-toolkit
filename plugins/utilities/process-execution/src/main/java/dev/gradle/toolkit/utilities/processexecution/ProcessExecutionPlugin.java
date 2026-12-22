package dev.gradle.toolkit.utilities.processexecution;

import org.gradle.api.Plugin;
import org.gradle.api.Project;

import java.util.Set;

/**
 * Makes the process task type available by its simple name.
 */
public final class ProcessExecutionPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        project.getExtensions().getExtraProperties().set("RunProcess", RunProcess.class);
        project.getTasks().withType(RunProcess.class).configureEach(task -> {
            task.getWorkingDirectory().convention(project.getLayout().getProjectDirectory());
            task.getTimeoutSeconds().convention(300L);
            task.getAllowedExitCodes().convention(Set.of(0));
        });
    }
}
