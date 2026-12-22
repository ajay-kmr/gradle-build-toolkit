package dev.gradle.toolkit.testing.testreporting;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.tasks.testing.Test;

/**
 * Summarizes test results in a file that tools can read.
 */
public final class TestReportingPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        TestReportingExtension extension =
                project.getExtensions().create("testReporting", TestReportingExtension.class);
        extension.getOutputFile().convention(
                project.getLayout().getBuildDirectory().file("reports/test-summary/summary.json"));
        TaskProvider<SummarizeTests> summary =
                project.getTasks().register("testSummary", SummarizeTests.class, task -> {
                    task.setGroup("verification");
                    task.setDescription("Summarizes the latest test results in a JSON file.");
                    task.getResultsDirectory().set(
                            project.getLayout().getBuildDirectory().dir("test-results"));
                    task.getOutputFile().set(extension.getOutputFile());
                    // Ordering only: depending on tests would skip the summary when one fails.
                    task.mustRunAfter(project.getTasks().withType(Test.class));
                });
        project.getTasks().withType(Test.class).configureEach(test -> test.finalizedBy(summary));
    }
}
