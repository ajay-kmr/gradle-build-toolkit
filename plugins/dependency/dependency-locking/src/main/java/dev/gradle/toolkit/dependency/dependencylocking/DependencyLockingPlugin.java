package dev.gradle.toolkit.dependency.dependencylocking;

import org.gradle.api.GradleException;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.artifacts.ResolutionStrategy;
import org.gradle.api.artifacts.dsl.LockMode;

import java.util.List;
import java.util.Locale;

/**
 * Activates Gradle dependency locking.
 */
public final class DependencyLockingPlugin implements Plugin<Project> {
    private static final List<String> CLASSPATHS =
            List.of("compileClasspath", "runtimeClasspath", "testCompileClasspath", "testRuntimeClasspath");

    @Override
    public void apply(Project project) {
        DependencyLockingExtension extension =
                project.getExtensions().create("lockedDependencies", DependencyLockingExtension.class);
        extension.getLockMode().convention("default");
        extension.getConfigurations().convention(CLASSPATHS);
        // Locking must be set before anything resolves, and after the consumer has chosen.
        project.afterEvaluate(evaluated -> {
            project.getDependencyLocking().getLockMode().set(
                    LockMode.valueOf(extension.getLockMode().get().toUpperCase(Locale.ROOT)));
            List<String> names = extension.getConfigurations().get();
            requireKnown(project, names);
            warnWithoutLockFile(project, names);
            project.getConfigurations().configureEach(configuration -> {
                if (names.contains(configuration.getName())) {
                    configuration.resolutionStrategy(ResolutionStrategy::activateDependencyLocking);
                }
            });
        });
    }

    /**
     * The default names are exempt: they are missing from a project without a Java plugin.
     */
    private static void requireKnown(Project project, List<String> names) {
        List<String> unknown = names.stream()
                .filter(name -> !CLASSPATHS.contains(name) && !project.getConfigurations().getNames().contains(name))
                .toList();
        if (!unknown.isEmpty()) {
            throw new GradleException("lockedDependencies.configurations names " + unknown + ", but " + project
                    + " has no such configuration. Run './gradlew resolvableConfigurations' to list them.");
        }
    }

    /**
     * Strict mode needs no warning, because Gradle itself fails without lock state.
     */
    private static void warnWithoutLockFile(Project project, List<String> names) {
        var locking = project.getDependencyLocking();
        if (locking.getLockMode().get() != LockMode.STRICT
                && !project.getGradle().getStartParameter().isWriteDependencyLocks()
                && names.stream().anyMatch(project.getConfigurations().getNames()::contains)
                && !project.getProviders().fileContents(locking.getLockFile()).getAsText().isPresent()) {
            project.getLogger().warn("No dependency versions are locked in {}, because {} does not exist. "
                            + "Create it with './gradlew {} --write-locks' and commit it.",
                    project, locking.getLockFile().get(), project.absoluteProjectPath("dependencies"));
        }
    }
}
