package dev.gradle.toolkit.publishing.helmpublishing;

import dev.gradle.toolkit.processutils.ProcessFailedException;
import dev.gradle.toolkit.processutils.ProcessRequest;
import dev.gradle.toolkit.processutils.ProcessRunner;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

/**
 * Pushes a packaged chart to an OCI registry, which the upstream plugin does not support, if the consumer opted in.
 */
@DisableCachingByDefault(because = "It changes a registry")
public abstract class HelmPush extends DefaultTask {
    /**
     * The packaged chart.
     */
    @InputFile
    @PathSensitive(PathSensitivity.NAME_ONLY)
    public abstract RegularFileProperty getChartPackage();

    /**
     * The name or path of the executable.
     */
    @Input
    public abstract Property<String> getExecutable();

    /**
     * The OCI registry.
     */
    @Input
    @Optional
    public abstract Property<String> getRegistry();

    /**
     * Whether charts may be pushed.
     */
    @Input
    public abstract Property<Boolean> getAllowPush();

    /**
     * How long the push may take, in seconds.
     */
    @Input
    public abstract Property<Long> getTimeoutSeconds();

    /**
     * Pushes the chart.
     */
    @TaskAction
    public void push() throws InterruptedException {
        if (!getAllowPush().get()) {
            throw new GradleException("Pushing charts is not enabled. Set helmPublishing.allowPush to true.");
        }
        if (!getRegistry().getOrElse("").startsWith("oci://")) {
            throw new GradleException("helmPublishing.registry must start with oci://, "
                    + "for example oci://registry.example.com/charts.");
        }
        Path chart = getChartPackage().get().getAsFile().toPath();
        try {
            ProcessRunner.run(ProcessRequest.of(
                    List.of(getExecutable().get(), "push", chart.toString(), getRegistry().get()),
                    getTemporaryDir().toPath(), Duration.ofSeconds(getTimeoutSeconds().get())));
        } catch (ProcessFailedException e) {
            throw new GradleException(e.getMessage() + " Helm is configured by helmPublishing.executable.", e);
        }
        getLogger().lifecycle("Pushed {} to {}", chart.getFileName(), getRegistry().get());
    }
}
