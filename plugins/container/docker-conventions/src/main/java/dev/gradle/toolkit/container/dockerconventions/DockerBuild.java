package dev.gradle.toolkit.container.dockerconventions;

import dev.gradle.toolkit.processutils.ProcessFailedException;
import dev.gradle.toolkit.processutils.ProcessRequest;
import dev.gradle.toolkit.processutils.ProcessRunner;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

/**
 * Runs {@code docker build}.
 */
@UntrackedTask(because = "Docker stores the image and decides itself what to rebuild")
public abstract class DockerBuild extends DefaultTask {
    /**
     * The name or path of the executable.
     */
    @Input
    public abstract Property<String> getExecutable();

    /**
     * The image name.
     */
    @Input
    public abstract Property<String> getImageName();

    /**
     * The tags.
     */
    @Input
    public abstract ListProperty<String> getTags();

    /**
     * The image labels.
     */
    @Input
    public abstract MapProperty<String, String> getLabels();

    /**
     * The Dockerfile.
     */
    @Internal
    public abstract RegularFileProperty getDockerfile();

    /**
     * The build context.
     */
    @Internal
    public abstract DirectoryProperty getContextDirectory();

    /**
     * How long the build may take, in seconds.
     */
    @Input
    public abstract Property<Long> getTimeoutSeconds();

    /**
     * Builds the image.
     */
    @TaskAction
    public void build() throws InterruptedException {
        if (getTags().get().isEmpty()) {
            throw new GradleException("No image tags are configured. Set dockerConventions.tags.");
        }
        Path context = getContextDirectory().get().getAsFile().toPath();
        List<String> command = new ArrayList<>(List.of(getExecutable().get(), "build",
                "--file", getDockerfile().get().getAsFile().getPath()));
        getTags().get().forEach(tag -> command.addAll(List.of("--tag", getImageName().get() + ":" + tag)));
        new TreeMap<>(getLabels().get()).forEach((name, value) -> command.addAll(List.of("--label", name + "=" + value)));
        command.add(context.toString());
        try {
            ProcessRunner.run(ProcessRequest.of(command, context, Duration.ofSeconds(getTimeoutSeconds().get())));
        } catch (ProcessFailedException e) {
            throw new GradleException(e.getMessage() + " Docker is configured by dockerConventions.executable.", e);
        }
        getLogger().lifecycle("Built {}:{}", getImageName().get(), String.join(", ", getTags().get()));
    }
}
