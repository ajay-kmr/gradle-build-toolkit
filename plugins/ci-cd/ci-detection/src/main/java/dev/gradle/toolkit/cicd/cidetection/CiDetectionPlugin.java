package dev.gradle.toolkit.cicd.cidetection;

import org.gradle.api.Plugin;
import org.gradle.api.Project;

/**
 * Detects the CI system that runs the build.
 */
public final class CiDetectionPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        CiDetectionExtension extension = project.getExtensions().create("ciEnvironment", CiDetectionExtension.class);
        project.getTasks().register("ciInfo", PrintCiInfo.class, task -> {
            task.setGroup("help");
            task.setDescription("Prints the detected CI environment.");
            task.getProvider().set(extension.getProvider().map(Enum::name));
            task.getBuildNumber().set(extension.getBuildNumber());
            task.getBranch().set(extension.getBranch());
        });
    }
}
