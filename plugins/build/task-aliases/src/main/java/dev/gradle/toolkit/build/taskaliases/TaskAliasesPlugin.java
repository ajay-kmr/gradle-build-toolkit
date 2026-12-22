package dev.gradle.toolkit.build.taskaliases;

import org.gradle.api.GradleException;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.Task;
import org.gradle.api.publish.maven.tasks.AbstractPublishToMaven;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

/**
 * Lets tasks run under other names.
 */
public final class TaskAliasesPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        TaskAliasesExtension extension = project.getExtensions().create("taskAliases", TaskAliasesExtension.class);
        // Without an order, "build publish" could publish before a test fails.
        project.getPluginManager().withPlugin("lifecycle-base", plugin -> {
            var check = project.getTasks().named("check");
            project.getTasks().withType(AbstractPublishToMaven.class).configureEach(task -> task.mustRunAfter(check));
        });
        // Only now is it known which tasks and aliases the build script has added.
        project.afterEvaluate(evaluated -> {
            extension.getAliases().get().forEach((name, tasks) -> {
                requireValid(project, name, tasks);
                register(project, name, tasks, tasks);
            });
            // The settings plugin applies this plugin first. Nested, this still sees what other plugins add at the end.
            project.afterEvaluate(last -> registerShared(project, extension));
        });
    }

    /**
     * Like names on Gradle's command line, the tasks of a shared alias run in every project that has them.
     */
    private static void registerShared(Project project, TaskAliasesExtension extension) {
        Map<String, List<String>> waiting = new LinkedHashMap<>(extension.getSharedAliases().get());
        waiting.keySet().removeAll(extension.getAliases().get().keySet());
        waiting.forEach((name, tasks) -> {
            requireValid(project, name, tasks);
            if (tasks.stream().anyMatch(task -> task.indexOf(':') > 0)) {
                throw new GradleException("The shared alias '" + name + "' names a task by a relative path. Start the path "
                        + "with a colon, such as ':app:run'.");
            }
        });
        // An alias can run another one that is defined after it.
        boolean added = true;
        while (added) {
            added = waiting.entrySet().removeIf(alias -> {
                boolean applies = alias.getValue().stream().anyMatch(task -> has(project, task));
                if (applies) {
                    register(project, alias.getKey(), alias.getValue(), existing(project, alias.getKey(), alias.getValue()));
                }
                return applies;
            });
        }
    }

    private static boolean has(Project project, String task) {
        return task.startsWith(":") || project.getTasks().getNames().contains(task);
    }

    /**
     * Leaves out tasks that only other projects have, but not misspelled ones.
     */
    private static Callable<List<String>> existing(Project project, String name, List<String> tasks) {
        return () -> tasks.stream().filter(task -> {
            boolean here = has(project, task);
            if (!here && project.getRootProject().getAllprojects().stream().noneMatch(other -> has(other, task))) {
                String problem = "The shared alias '" + name + "' runs '" + task + "', but no project has that task";
                // With configuration on demand, the project that has it may not be configured.
                if (!project.getGradle().getStartParameter().isConfigureOnDemand()) {
                    throw new GradleException(problem + ".");
                }
                project.getLogger().warn("{} among those configured on demand.", problem);
            }
            return here;
        }).toList();
    }

    /**
     * Gradle's "publish" succeeds without a repository. Dependencies are computed before any task runs.
     */
    private static Callable<List<Object>> requireSomethingToPublish(Project project, String name) {
        return () -> {
            Task publish = project.getTasks().findByName("publish");
            if (publish != null && publish.getTaskDependencies().getDependencies(publish).isEmpty()) {
                throw new GradleException("The alias '" + name + "' would publish nothing, because " + project + " has no "
                        + "repository or no publication. Set mavenPublishing.repositoryUrl or the Gradle property "
                        + "mavenRepositoryUrl, or configure the publishing block.");
            }
            return List.of();
        };
    }

    private static void requireValid(Project project, String name, List<String> tasks) {
        String problem = null;
        if (name.isBlank() || name.matches(".*[/\\\\:<>\"?*|\\s].*")) {
            problem = "is not a valid task name";
        } else if (project.getTasks().getNames().contains(name)) {
            problem = "is already a task of " + project + ". Choose another name";
        } else if (tasks.isEmpty()) {
            problem = "names no task to run";
        } else if (tasks.size() > 1 && tasks.stream().anyMatch(task -> task.matches("(.*:)?clean"))) {
            problem = "combines clean with other tasks, and Gradle could run clean last. Leave it out and run './gradlew "
                    + "clean " + name + "'";
        }
        if (problem != null) {
            throw new GradleException("The alias '" + name + "' " + problem + ".");
        }
    }

    private static void register(Project project, String name, List<String> tasks, Object dependencies) {
        project.getTasks().register(name, task -> {
            task.setGroup("task aliases");
            task.setDescription("Alias for " + String.join(" ", tasks) + ".");
            task.dependsOn(dependencies);
            if (tasks.contains("publish")) {
                task.dependsOn(requireSomethingToPublish(project, name));
            }
        });
    }
}
