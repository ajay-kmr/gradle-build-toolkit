package dev.gradle.toolkit.conventions.cicdstandard;

import dev.gradle.toolkit.cicd.buildmetadata.BuildMetadataPlugin;
import dev.gradle.toolkit.cicd.cidetection.CiDetectionPlugin;
import dev.gradle.toolkit.git.gitmetadata.GitMetadataPlugin;
import org.gradle.api.Plugin;
import org.gradle.api.Project;

import java.util.List;

/**
 * The standard metadata for builds in delivery pipelines.
 */
public final class CiCdStandardPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        List.of(GitMetadataPlugin.class, CiDetectionPlugin.class, BuildMetadataPlugin.class)
                .forEach(project.getPluginManager()::apply);
        project.getTasks().register("ciMetadata", task -> {
            task.setGroup("build");
            task.setDescription("Writes Git, build and artifact metadata.");
            task.dependsOn("gitMetadata", "generateBuildInfo", "generateArtifactMetadata");
        });
    }
}
