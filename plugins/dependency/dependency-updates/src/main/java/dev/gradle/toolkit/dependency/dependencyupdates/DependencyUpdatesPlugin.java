package dev.gradle.toolkit.dependency.dependencyupdates;

import com.github.benmanes.gradle.versions.VersionsPlugin;
import com.github.benmanes.gradle.versions.updates.DependencyUpdatesTask;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.provider.Provider;

import java.util.regex.Pattern;

/**
 * Reports newer dependency versions with the Gradle Versions Plugin.
 */
public final class DependencyUpdatesPlugin implements Plugin<Project> {
    private static final Pattern PRE_RELEASE =
            Pattern.compile("(?i).*[.\\-+_](alpha|beta|rc|cr|m|milestone|pre|preview|ea|dev|snapshot)[.\\-+_\\d]*.*");

    @Override
    public void apply(Project project) {
        DependencyUpdatesExtension extension =
                project.getExtensions().create("dependencyUpdateChecks", DependencyUpdatesExtension.class);
        extension.getIncludePreReleases().convention(false);
        Provider<Boolean> includePreReleases = extension.getIncludePreReleases();
        project.getPluginManager().apply(VersionsPlugin.class);
        project.getTasks().withType(DependencyUpdatesTask.class).configureEach(task -> {
            task.notCompatibleWithConfigurationCache("The Gradle Versions Plugin uses the project while it runs");
            task.setCheckForGradleUpdate(false);
            task.rejectVersionIf(selection -> !includePreReleases.get()
                    && isPreRelease(selection.getCandidate().getVersion()) && !isPreRelease(selection.getCurrentVersion()));
        });
    }

    static boolean isPreRelease(String version) {
        return PRE_RELEASE.matcher(version).matches();
    }
}
