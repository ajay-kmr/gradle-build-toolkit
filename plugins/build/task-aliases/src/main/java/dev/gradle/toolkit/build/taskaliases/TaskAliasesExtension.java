package dev.gradle.toolkit.build.taskaliases;

import org.gradle.api.provider.MapProperty;

import java.util.List;

/**
 * Configures other names for tasks.
 */
public abstract class TaskAliasesExtension {
    /**
     * The tasks to run, by alias.
     */
    public abstract MapProperty<String, List<String>> getAliases();

    /**
     * Aliases that all projects of the build share, as the settings plugin sets them. In each project, they run those of
     * their tasks that the project has. An alias of the project with the same name wins.
     */
    public abstract MapProperty<String, List<String>> getSharedAliases();

    /**
     * Adds an alias.
     *
     * @param name  the new name
     * @param tasks the names or paths of the tasks to run
     */
    public void alias(String name, String... tasks) {
        getAliases().put(name, List.of(tasks));
    }
}
