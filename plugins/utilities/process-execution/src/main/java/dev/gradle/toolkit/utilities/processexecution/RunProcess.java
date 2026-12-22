package dev.gradle.toolkit.utilities.processexecution;

import dev.gradle.toolkit.fileutils.TextFiles;
import dev.gradle.toolkit.processutils.ProcessOutput;
import dev.gradle.toolkit.processutils.ProcessRequest;
import dev.gradle.toolkit.processutils.ProcessRunner;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.provider.SetProperty;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Runs an executable with literal arguments.
 */
@DisableCachingByDefault(because = "The effects of a process are unknown")
public abstract class RunProcess extends DefaultTask {
    /**
     * The name or path of the executable.
     */
    @Input
    public abstract Property<String> getExecutable();

    /**
     * The arguments. No shell interprets them.
     */
    @Input
    public abstract ListProperty<String> getArguments();

    /**
     * Variables added to the environment. They are tracked by name only, since values may be secret.
     */
    @Internal
    public abstract MapProperty<String, String> getEnvironment();

    /**
     * The directory to run in.
     */
    @Internal
    public abstract DirectoryProperty getWorkingDirectory();

    /**
     * How long the process may run, in seconds.
     */
    @Input
    public abstract Property<Long> getTimeoutSeconds();

    /**
     * The exit codes that count as success.
     */
    @Input
    public abstract SetProperty<Integer> getAllowedExitCodes();

    /**
     * Where to write standard output. Without it, output is logged.
     */
    @OutputFile
    @Optional
    public abstract RegularFileProperty getOutputFile();

    /**
     * Never skips: other inputs of the process are unknown.
     */
    public RunProcess() {
        getOutputs().upToDateWhen(task -> false);
    }

    /**
     * Runs the process.
     */
    @TaskAction
    public void run() throws IOException, InterruptedException {
        List<String> command = new ArrayList<>();
        command.add(getExecutable().get());
        command.addAll(getArguments().get());
        ProcessOutput output = ProcessRunner.run(new ProcessRequest(command,
                getWorkingDirectory().get().getAsFile().toPath(), getEnvironment().get(),
                Duration.ofSeconds(getTimeoutSeconds().get()), getAllowedExitCodes().get()));
        if (getOutputFile().isPresent()) {
            TextFiles.write(getOutputFile().get().getAsFile().toPath(), output.output());
        } else if (!output.output().isBlank()) {
            getLogger().lifecycle(output.output().stripTrailing());
        }
        if (!output.error().isBlank()) {
            getLogger().info(output.error().stripTrailing());
        }
    }
}
