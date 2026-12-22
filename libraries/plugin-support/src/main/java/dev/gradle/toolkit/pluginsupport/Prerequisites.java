package dev.gradle.toolkit.pluginsupport;

import org.gradle.api.Project;

import java.util.function.BooleanSupplier;

/**
 * Warns about plugins that cannot do anything, because the project lacks what they build on.
 */
public final class Prerequisites {
    private Prerequisites() {
    }

    /**
     * Warns if the project still has no Java plugin once it is configured.
     */
    public static void warnWithoutJava(Project project, String plugin) {
        warnWithoutJava(project, plugin, "has no effect");
    }

    /**
     * Warns if the project still has no Java plugin once it is configured, and names what is missing as a result.
     */
    public static void warnWithoutJava(Project project, String plugin, String consequence) {
        warnUnless(project, plugin, consequence, "it has no Java plugin. Apply one",
                () -> project.getPluginManager().hasPlugin("java"));
    }

    /**
     * Warns if a condition does not hold once the project is configured.
     */
    public static void warnUnless(Project project, String plugin, String consequence, String reason,
                                  BooleanSupplier condition) {
        // Nested, this runs after other plugins have finished their own work at the end of the configuration.
        project.afterEvaluate(evaluated -> project.afterEvaluate(last -> {
            if (!condition.getAsBoolean()) {
                project.getLogger().warn("{} {} in {}, because {}, or do not apply {} here.", plugin, consequence, project,
                        reason, plugin);
            }
        }));
    }
}
