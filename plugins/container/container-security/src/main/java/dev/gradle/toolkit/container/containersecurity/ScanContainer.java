package dev.gradle.toolkit.container.containersecurity;

import dev.gradle.toolkit.processutils.ProcessFailedException;
import dev.gradle.toolkit.processutils.ProcessOutput;
import dev.gradle.toolkit.processutils.ProcessRequest;
import dev.gradle.toolkit.processutils.ProcessRunner;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Runs Trivy and fails if it finds severe vulnerabilities.
 */
@UntrackedTask(because = "Neither the image nor the vulnerability database is tracked by Gradle")
public abstract class ScanContainer extends DefaultTask {
    /**
     * An exit code that Trivy does not use itself, to tell findings from errors.
     */
    private static final int VULNERABILITIES_FOUND = 42;
    private static final List<String> SEVERITIES = List.of("UNKNOWN", "LOW", "MEDIUM", "HIGH", "CRITICAL");

    /**
     * The name or path of the executable.
     */
    @Input
    public abstract Property<String> getExecutable();

    /**
     * The image to scan.
     */
    @Input
    @Optional
    public abstract Property<String> getImage();

    /**
     * The lowest severity that fails.
     */
    @Input
    public abstract Property<String> getFailOnSeverity();

    /**
     * Whether to ignore vulnerabilities without a fix.
     */
    @Input
    public abstract Property<Boolean> getIgnoreUnfixed();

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
    public void scan() throws IOException, InterruptedException {
        if (!getImage().isPresent()) {
            throw new GradleException("No image is configured. Set containerSecurity.image, for example to team/app:1.0.");
        }
        int lowest = SEVERITIES.indexOf(getFailOnSeverity().get().toUpperCase(Locale.ROOT));
        if (lowest < 0) {
            throw new GradleException("containerSecurity.failOnSeverity is '" + getFailOnSeverity().get()
                    + "' but must be one of " + SEVERITIES + ".");
        }
        Path report = getReportFile().get().getAsFile().toPath();
        Files.createDirectories(report.getParent());
        List<String> command = new ArrayList<>(List.of(getExecutable().get(), "image", "--no-progress",
                "--format", "json", "--output", report.toString(),
                "--severity", String.join(",", SEVERITIES.subList(lowest, SEVERITIES.size())),
                "--exit-code", String.valueOf(VULNERABILITIES_FOUND)));
        if (getIgnoreUnfixed().get()) {
            command.add("--ignore-unfixed");
        }
        command.add(getImage().get());
        ProcessOutput output;
        try {
            output = ProcessRunner.run(new ProcessRequest(command, report.getParent(), Map.of(),
                    Duration.ofSeconds(getTimeoutSeconds().get()), Set.of(0, VULNERABILITIES_FOUND)));
        } catch (ProcessFailedException e) {
            throw new GradleException(e.getMessage() + " Trivy is configured by containerSecurity.executable.", e);
        }
        if (output.exitCode() == VULNERABILITIES_FOUND) {
            throw new GradleException("Trivy found vulnerabilities of severity "
                    + getFailOnSeverity().get().toUpperCase(Locale.ROOT) + " or higher in " + getImage().get()
                    + ". See " + report + ".");
        }
    }
}
