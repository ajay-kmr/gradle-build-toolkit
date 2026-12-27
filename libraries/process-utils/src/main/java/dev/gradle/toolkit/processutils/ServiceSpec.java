package dev.gradle.toolkit.processutils;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * A long-running program for {@link ServiceRunner}. Arguments are passed literally; no shell is involved.
 *
 * @param name        the name in messages
 * @param command     the executable and its arguments
 * @param directory   the working directory
 * @param environment variables added to the inherited environment
 * @param required    whether the others are stopped when this one ends right after its start
 */
public record ServiceSpec(String name, List<String> command, Path directory, Map<String, String> environment,
                          boolean required) {
    /**
     * Copies the collections and rejects an empty command.
     */
    public ServiceSpec {
        command = List.copyOf(command);
        environment = Map.copyOf(environment);
        if (command.isEmpty() || command.get(0).isBlank()) {
            throw new IllegalArgumentException("No executable given for '" + name + "'.");
        }
    }

    /** Leaves out the arguments and the environment, since they may hold secrets. */
    @Override
    public String toString() {
        return "ServiceSpec[" + name + "]";
    }
}
