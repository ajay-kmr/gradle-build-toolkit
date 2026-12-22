package dev.gradle.toolkit.build.buildcompatibility;

import org.gradle.api.GradleException;
import org.gradle.api.JavaVersion;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.util.GradleVersion;

import java.util.ArrayList;
import java.util.List;

/**
 * Stops builds that run on an unsupported Gradle or Java version.
 */
public final class BuildCompatibilityPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        BuildCompatibilityExtension extension =
                project.getExtensions().create("buildCompatibility", BuildCompatibilityExtension.class);
        project.afterEvaluate(evaluated -> {
            List<String> problems = problems(extension, GradleVersion.current().getVersion(),
                    Integer.parseInt(JavaVersion.current().getMajorVersion()));
            if (!problems.isEmpty()) {
                throw new GradleException(String.join("\n", problems));
            }
        });
    }

    static List<String> problems(BuildCompatibilityExtension extension, String gradle, int java) {
        List<String> problems = new ArrayList<>();
        GradleVersion current = GradleVersion.version(gradle);
        if (extension.getMinimumGradle().isPresent()
                && current.compareTo(GradleVersion.version(extension.getMinimumGradle().get())) < 0) {
            problems.add("This build runs on Gradle " + gradle + " but requires " + extension.getMinimumGradle().get()
                    + " or later. Update the Gradle wrapper.");
        }
        if (extension.getMaximumGradle().isPresent()
                && current.compareTo(GradleVersion.version(extension.getMaximumGradle().get())) > 0) {
            problems.add("This build runs on Gradle " + gradle + " but supports at most "
                    + extension.getMaximumGradle().get() + ". Use the Gradle wrapper.");
        }
        if (extension.getMinimumJava().isPresent() && java < extension.getMinimumJava().get()) {
            problems.add("Gradle runs on Java " + java + " but this build requires " + extension.getMinimumJava().get()
                    + " or later. Change JAVA_HOME.");
        }
        if (extension.getMaximumJava().isPresent() && java > extension.getMaximumJava().get()) {
            problems.add("Gradle runs on Java " + java + " but this build supports at most "
                    + extension.getMaximumJava().get() + ". Change JAVA_HOME.");
        }
        return problems;
    }
}
