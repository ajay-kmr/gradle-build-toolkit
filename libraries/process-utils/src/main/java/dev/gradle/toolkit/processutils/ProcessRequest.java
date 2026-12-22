package dev.gradle.toolkit.processutils;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A process to run. Arguments are passed literally; no shell is involved.
 *
 * @param command          the executable and its arguments
 * @param directory        the working directory
 * @param environment      variables added to the inherited environment
 * @param timeout          how long it may run
 * @param allowedExitCodes exit codes that count as success
 */
public record ProcessRequest(List<String> command, Path directory, Map<String, String> environment,
                             Duration timeout, Set<Integer> allowedExitCodes) {
    /**
     * Copies the collections and rejects an empty command or a timeout that is not positive.
     */
    public ProcessRequest {
        command = List.copyOf(command);
        environment = Map.copyOf(environment);
        allowedExitCodes = Set.copyOf(allowedExitCodes);
        if (command.isEmpty() || command.get(0).isBlank()) {
            throw new IllegalArgumentException("No executable given.");
        }
        if (!timeout.isPositive()) {
            throw new IllegalArgumentException("Timeout must be positive but is " + timeout + ".");
        }
    }

    /**
     * Creates a request that expects exit code 0 and adds no variables.
     */
    public static ProcessRequest of(List<String> command, Path directory, Duration timeout) {
        return new ProcessRequest(command, directory, Map.of(), timeout, Set.of(0));
    }
}
