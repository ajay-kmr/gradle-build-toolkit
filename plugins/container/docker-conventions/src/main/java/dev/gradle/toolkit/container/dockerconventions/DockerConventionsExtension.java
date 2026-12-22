package dev.gradle.toolkit.container.dockerconventions;

import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.provider.Property;

/**
 * Configures the container image.
 */
public abstract class DockerConventionsExtension {
    /**
     * The name or path of the Docker executable.
     */
    public abstract Property<String> getExecutable();

    /**
     * The image name without a tag.
     */
    public abstract Property<String> getImageName();

    /**
     * The tags.
     */
    public abstract ListProperty<String> getTags();

    /**
     * The image labels.
     */
    public abstract MapProperty<String, String> getLabels();

    /**
     * The project's own Dockerfile. Without it, one is generated.
     */
    public abstract RegularFileProperty getDockerfile();

    /**
     * The build context for the project's own Dockerfile.
     */
    public abstract DirectoryProperty getContextDirectory();

    /**
     * The executable JAR for the generated Dockerfile.
     */
    public abstract RegularFileProperty getJar();

    /**
     * The base image for the generated Dockerfile.
     */
    public abstract Property<String> getBaseImage();

    /**
     * How long the build may take, in seconds.
     */
    public abstract Property<Long> getTimeoutSeconds();
}
