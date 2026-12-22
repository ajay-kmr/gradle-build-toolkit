package dev.gradle.toolkit.cicd.buildmetadata;

import org.gradle.api.Action;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Nested;

/**
 * Configures all metadata files.
 */
public abstract class BuildMetadataExtension {
    /**
     * Entries for the project, build and deployment files, such as an owner.
     */
    public abstract MapProperty<String, String> getAttributes();

    /**
     * The directory to write to.
     */
    public abstract DirectoryProperty getOutputDirectory();

    /**
     * Returns the options of the build file.
     */
    @Nested
    public abstract BuildOptions getBuild();

    /**
     * Returns the options of the deployment file.
     */
    @Nested
    public abstract DeploymentOptions getDeployment();

    /**
     * Returns the options of the artifact file.
     */
    @Nested
    public abstract ArtifactOptions getArtifacts();

    /**
     * Configures the build file.
     */
    public void build(Action<? super BuildOptions> action) {
        action.execute(getBuild());
    }

    /**
     * Configures the deployment file.
     */
    public void deployment(Action<? super DeploymentOptions> action) {
        action.execute(getDeployment());
    }

    /**
     * Configures the artifact file.
     */
    public void artifacts(Action<? super ArtifactOptions> action) {
        action.execute(getArtifacts());
    }

    /**
     * Options of the build file.
     */
    public abstract static class BuildOptions {
        /**
         * Whether to record the build time. The file then changes with every build.
         */
        public abstract Property<Boolean> getIncludeTime();

        /**
         * Entries for this file only. They replace shared entries with the same name.
         */
        public abstract MapProperty<String, String> getAttributes();
    }

    /**
     * Options of the deployment file.
     */
    public abstract static class DeploymentOptions {
        /**
         * The target environment.
         */
        public abstract Property<String> getEnvironment();

        /**
         * Entries for this file only. They replace shared entries with the same name.
         */
        public abstract MapProperty<String, String> getAttributes();
    }

    /**
     * Options of the artifact file.
     */
    public abstract static class ArtifactOptions {
        /**
         * The files to describe. By default, the output of every archive task.
         */
        public abstract ConfigurableFileCollection getFiles();
    }
}
