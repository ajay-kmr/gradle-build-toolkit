package dev.gradle.toolkit.pluginsupport;

import org.gradle.api.Project;
import org.gradle.api.plugins.ExtraPropertiesExtension;
import org.gradle.api.tasks.bundling.AbstractArchiveTask;

import java.util.Set;

/**
 * Keeps the Spring configuration of one developer's machine out of everything that is handed on, since it often holds
 * passwords. The files stay in the resources directory, so running and testing the project still finds them. A developer
 * can have them packed with the Gradle property {@value #INCLUDE_PROPERTY}.
 */
public final class LocalConfiguration {
    /**
     * The names of the files, in whatever directory they are.
     */
    public static final Set<String> FILE_NAMES =
            Set.of("application-local.yml", "application-local.yaml", "application-local.properties");

    /**
     * The Gradle property that packs the files if it is {@code true}. Any other value leaves them out.
     */
    public static final String INCLUDE_PROPERTY = "includeLocalConfiguration";

    // Text, since plugins from different class loaders cannot share a type of the toolkit.
    private static final String APPLIED = "dev.gradle.toolkit.localConfiguration";

    private static final String[] PATTERNS =
            FILE_NAMES.stream().sorted().map(name -> "**/" + name).toArray(String[]::new);

    private LocalConfiguration() {
    }

    /**
     * Returns whether the files are packed.
     */
    public static boolean isIncluded(Project project) {
        return project.getProviders().gradleProperty(INCLUDE_PROPERTY).map(Boolean::parseBoolean).getOrElse(false);
    }

    /**
     * Excludes the files from every archive of the project, or warns if they are included. Only the first call for a
     * project has an effect.
     */
    public static void excludeFromArchives(Project project) {
        ExtraPropertiesExtension extra = project.getExtensions().getExtraProperties();
        if (extra.has(APPLIED)) {
            return;
        }
        extra.set(APPLIED, true);
        if (isIncluded(project)) {
            project.getLogger().warn("{} is true: archives and images of {} may contain passwords from {}. "
                    + "Do not publish or share them.", INCLUDE_PROPERTY, project, "application-local.*");
            return;
        }
        // The root of all parts: WEB-INF of a WAR and META-INF of a JAR do not inherit what the task itself excludes.
        project.getTasks().withType(AbstractArchiveTask.class)
                .configureEach(archive -> archive.getRootSpec().exclude(PATTERNS));
    }
}
