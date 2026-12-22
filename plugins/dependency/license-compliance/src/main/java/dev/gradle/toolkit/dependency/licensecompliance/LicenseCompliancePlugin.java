package dev.gradle.toolkit.dependency.licensecompliance;

import com.github.jk1.license.LicenseReportExtension;
import com.github.jk1.license.LicenseReportPlugin;
import com.github.jk1.license.filter.DependencyFilter;
import com.github.jk1.license.filter.LicenseBundleNormalizer;
import com.github.jk1.license.render.JsonReportRenderer;
import com.github.jk1.license.render.ReportRenderer;
import org.gradle.api.Plugin;
import org.gradle.api.Project;

import java.io.File;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;

/**
 * Reports dependency licenses and checks them against an allow list.
 */
public final class LicenseCompliancePlugin implements Plugin<Project> {
    private static final Set<String> UPSTREAM_TASKS =
            Set.of("generateLicenseReport", "checkLicensePreparation", "checkLicense");

    @Override
    public void apply(Project project) {
        LicenseComplianceExtension extension =
                project.getExtensions().create("licenseCompliance", LicenseComplianceExtension.class);
        project.getPluginManager().apply(LicenseReportPlugin.class);
        File allowed = project.getLayout().getBuildDirectory().file("tmp/license-compliance/allowed.json").get().getAsFile();
        LicenseReportExtension upstream = project.getExtensions().getByType(LicenseReportExtension.class);
        upstream.filters = new DependencyFilter[]{new LicenseBundleNormalizer()};
        upstream.renderers = new ReportRenderer[]{new JsonReportRenderer("licenses.json")};
        upstream.allowedLicensesFile = allowed;
        var writeAllowed = project.getTasks().register("writeAllowedLicenses", WriteAllowedLicenses.class, task -> {
            task.setDescription("Writes the allow list for the license check.");
            task.getAllowedLicenses().set(extension.getAllowedLicenses());
            task.getOutputFile().set(allowed);
        });
        project.getTasks().named(UPSTREAM_TASKS::contains).configureEach(task -> {
            task.notCompatibleWithConfigurationCache("The license report plugin uses the project while it runs");
            if (!task.getName().equals("generateLicenseReport")) {
                task.dependsOn(writeAllowed);
            }
        });
        project.getTasks().register("checkLicenses", task -> {
            task.setGroup("verification");
            task.setDescription("Reports dependency licenses and rejects those that are not allowed.");
            Callable<String> upstreamTask = () -> extension.getAllowedLicenses().getOrElse(List.of()).isEmpty()
                    ? "generateLicenseReport" : "checkLicense";
            task.dependsOn(upstreamTask);
        });
    }
}
