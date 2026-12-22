package dev.gradle.toolkit.pluginsupport;

import org.gradle.api.Project;
import org.gradle.api.Task;
import org.gradle.api.plugins.ExtraPropertiesExtension;
import org.gradle.api.provider.Provider;

/**
 * Decides for which projects no container image is built, because they are not applications.
 */
public final class ContainerImages {
    // Text, since plugins from different class loaders cannot share a type of the toolkit.
    private static final String REASON = "dev.gradle.toolkit.noContainerImage";

    private ContainerImages() {
    }

    /**
     * Declares that a project is not an application. The reason completes a sentence, such as "it is a library".
     */
    public static void declareNone(Project project, String reason) {
        project.getExtensions().getExtraProperties().set(REASON, reason);
    }

    /**
     * Returns why a project gets no image, or no value if it can get one. With the Spring Boot plugin, that depends on
     * whether {@code bootJar} is enabled, so query it only once the project is configured.
     */
    public static Provider<String> missingBecause(Project project) {
        return project.provider(() -> {
            if (project.getPluginManager().hasPlugin("org.springframework.boot")) {
                boolean disabled = project.getTasks().getNames().contains("bootJar")
                        && !project.getTasks().named("bootJar").get().getEnabled();
                return disabled ? "bootJar is disabled" : null;
            }
            ExtraPropertiesExtension extra = project.getExtensions().getExtraProperties();
            return extra.has(REASON) ? String.valueOf(extra.get(REASON)) : null;
        });
    }

    /**
     * Skips a task if there is a reason to, and says so.
     */
    public static void skip(Task task, Provider<String> reason) {
        String message = "Skipping " + task.getPath() + ", because this project gets no container image: {}.";
        task.onlyIf("the project gets a container image", element -> {
            if (reason.isPresent()) {
                element.getLogger().lifecycle(message, reason.get());
            }
            return !reason.isPresent();
        });
    }
}
