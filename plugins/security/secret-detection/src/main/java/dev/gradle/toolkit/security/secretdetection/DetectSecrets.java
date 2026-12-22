package dev.gradle.toolkit.security.secretdetection;

import dev.gradle.toolkit.processutils.ProcessFailedException;
import dev.gradle.toolkit.processutils.ProcessOutput;
import dev.gradle.toolkit.processutils.ProcessRequest;
import dev.gradle.toolkit.processutils.ProcessRunner;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Runs Gitleaks and fails if it finds secrets.
 */
@UntrackedTask(because = "It reads the whole source directory, including files that other tasks write")
public abstract class DetectSecrets extends DefaultTask {
    /**
     * An exit code that Gitleaks does not use itself, to tell findings from errors.
     */
    private static final int SECRETS_FOUND = 42;

    /**
     * The name or path of the executable.
     */
    @Input
    public abstract Property<String> getExecutable();

    /**
     * The directory to scan.
     */
    @Internal
    public abstract DirectoryProperty getSourceDirectory();

    /**
     * Whether to scan the Git history.
     */
    @Input
    public abstract Property<Boolean> getScanHistory();

    /**
     * A Gitleaks configuration.
     */
    @InputFile
    @Optional
    @PathSensitive(PathSensitivity.NONE)
    public abstract RegularFileProperty getConfigFile();

    /**
     * How long the scan may take, in seconds.
     */
    @Input
    public abstract Property<Long> getTimeoutSeconds();

    /**
     * The report to write.
     */
    @OutputFile
    public abstract RegularFileProperty getReportFile();

    /**
     * Runs the scan.
     */
    @TaskAction
    public void detect() throws IOException, InterruptedException {
        Path source = getSourceDirectory().get().getAsFile().toPath();
        Path report = getReportFile().get().getAsFile().toPath();
        Files.createDirectories(report.getParent());
        List<String> command = new ArrayList<>(List.of(getExecutable().get(), getScanHistory().get() ? "git" : "dir",
                source.toString(), "--redact", "--no-banner", "--report-format", "json",
                "--report-path", report.toString(), "--exit-code", String.valueOf(SECRETS_FOUND)));
        if (getConfigFile().isPresent()) {
            command.addAll(List.of("--config", getConfigFile().get().getAsFile().getPath()));
        }
        ProcessOutput output;
        try {
            output = ProcessRunner.run(new ProcessRequest(command, source, Map.of(),
                    Duration.ofSeconds(getTimeoutSeconds().get()), Set.of(0, SECRETS_FOUND)));
        } catch (ProcessFailedException e) {
            throw new GradleException(e.getMessage() + " Gitleaks is configured by secretDetection.executable.", e);
        }
        if (output.exitCode() == SECRETS_FOUND) {
            throw new GradleException("Gitleaks found possible secrets. See " + report
                    + ". Remove and revoke them, or allow false positives in secretDetection.configFile.");
        }
    }
}
