package dev.gradle.toolkit.testing.testcoverage;

import dev.gradle.toolkit.pluginsupport.Prerequisites;
import org.gradle.api.GradleException;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.plugins.JavaPlugin;
import org.gradle.testing.jacoco.plugins.JacocoPlugin;
import org.gradle.testing.jacoco.plugins.JacocoPluginExtension;
import org.gradle.testing.jacoco.tasks.JacocoCoverageVerification;
import org.gradle.testing.jacoco.tasks.JacocoReport;

import java.io.File;
import java.math.BigDecimal;
import java.util.List;

/**
 * Reports test coverage and enforces an optional minimum.
 */
public final class TestCoveragePlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        Prerequisites.warnWithoutJava(project, "test-coverage");
        TestCoverageExtension extension =
                project.getExtensions().create("testCoverage", TestCoverageExtension.class);
        extension.getJacocoVersion().convention("0.8.16");
        project.getPluginManager().withPlugin("java", plugin -> {
            project.getPluginManager().apply(JacocoPlugin.class);
            project.getTasks().withType(JacocoReport.class).configureEach(report -> {
                report.dependsOn(project.getTasks().named(JavaPlugin.TEST_TASK_NAME));
                report.reports(reports -> {
                    reports.getXml().getRequired().set(true);
                    reports.getHtml().getRequired().set(true);
                });
            });
            project.getTasks().named("check", check -> check.dependsOn(project.getTasks().named("jacocoTestReport")));
            // JaCoCo's version and limits are not lazy, so read the extension once the consumer has set it.
            project.afterEvaluate(evaluated -> {
                project.getExtensions().getByType(JacocoPluginExtension.class)
                        .setToolVersion(extension.getJacocoVersion().get());
                if (extension.getMinimumLineCoverage().isPresent()) {
                    enforce(project, extension);
                }
            });
        });
    }

    private static void enforce(Project project, TestCoverageExtension extension) {
        BigDecimal minimum = extension.getMinimumLineCoverage().get();
        if (minimum.signum() < 0 || minimum.compareTo(BigDecimal.ONE) > 0) {
            throw new GradleException("testCoverage.minimumLineCoverage is " + minimum
                    + " but must be from 0 to 1, for example 0.8 for 80%.");
        }
        var verification = project.getTasks().named("jacocoTestCoverageVerification", JacocoCoverageVerification.class);
        verification.configure(task -> {
            task.dependsOn(project.getTasks().named(JavaPlugin.TEST_TASK_NAME));
            // Without tests there is no coverage data. Gradle would skip the check, but the coverage is zero.
            task.setOnlyIf("a minimum is configured", spec -> true);
            List<Object> data = List.copyOf(task.getExecutionData().getFrom());
            task.getExecutionData().setFrom(project.files(data).filter(File::exists));
            task.violationRules(rules -> rules.rule(rule -> rule.limit(limit -> {
                limit.setCounter("LINE");
                limit.setValue("COVEREDRATIO");
                limit.setMinimum(minimum);
            })));
        });
        project.getTasks().named("check", check -> check.dependsOn(verification));
    }
}
