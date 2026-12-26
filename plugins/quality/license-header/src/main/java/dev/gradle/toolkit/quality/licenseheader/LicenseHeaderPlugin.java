package dev.gradle.toolkit.quality.licenseheader;

import com.diffplug.gradle.spotless.SpotlessExtension;
import com.diffplug.gradle.spotless.SpotlessPlugin;
import org.gradle.api.GradleException;
import org.gradle.api.Plugin;
import org.gradle.api.Project;

/**
 * Checks license headers of Java sources with Spotless.
 */
public final class LicenseHeaderPlugin implements Plugin<Project> {
    private static final String MISSING_HEADER = "No license header is configured. Set licenseHeader.header.";

    @Override
    public void apply(Project project) {
        LicenseHeaderExtension extension =
                project.getExtensions().create("licenseHeader", LicenseHeaderExtension.class);
        var check = project.getTasks().register("checkLicenseHeader", task -> {
            task.setGroup("verification");
            task.setDescription("Checks that Java sources start with the license header.");
        });
        var apply = project.getTasks().register("applyLicenseHeader", task -> {
            task.setGroup("verification");
            task.setDescription("Adds or updates the license header of Java sources.");
        });
        project.afterEvaluate(evaluated -> {
            if (!project.getPluginManager().hasPlugin("java")) {
                String problem = "license-header checks Java sources, but " + project + " has no Java plugin. "
                        + "Apply one, or do not apply license-header here.";
                check.configure(task -> task.doFirst(t -> fail(problem)));
                apply.configure(task -> task.doFirst(t -> fail(problem)));
                if (extension.getHeader().isPresent()) {
                    project.getPluginManager().withPlugin("lifecycle-base",
                            plugin -> project.getTasks().named("check", task -> task.dependsOn(check)));
                }
            }
        });
        project.getPluginManager().withPlugin("java", plugin -> {
            project.getPluginManager().apply(SpotlessPlugin.class);
            project.getTasks().named("check", task -> task.dependsOn(check));
            // Spotless takes the header eagerly, so read ours once the consumer has set it.
            project.afterEvaluate(evaluated -> {
                if (extension.getHeader().isPresent()) {
                    project.getExtensions().getByType(SpotlessExtension.class)
                            .java(java -> {
                                java.licenseHeader(extension.getHeader().get().strip() + "\n");
                                // Generated sources are not the project's to change.
                                java.targetExclude(project.fileTree(
                                        project.getLayout().getBuildDirectory().dir("generated")));
                            });
                    check.configure(task -> task.dependsOn("spotlessJavaCheck"));
                    apply.configure(task -> task.dependsOn("spotlessJavaApply"));
                } else {
                    check.configure(task -> task.doFirst(t -> fail(MISSING_HEADER)));
                    apply.configure(task -> task.doFirst(t -> fail(MISSING_HEADER)));
                }
            });
        });
    }

    private static void fail(String problem) {
        throw new GradleException(problem);
    }
}
