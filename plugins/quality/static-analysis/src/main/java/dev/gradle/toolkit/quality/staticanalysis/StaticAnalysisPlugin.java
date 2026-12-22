package dev.gradle.toolkit.quality.staticanalysis;

import com.github.spotbugs.snom.Confidence;
import com.github.spotbugs.snom.Effort;
import com.github.spotbugs.snom.SpotBugsExtension;
import com.github.spotbugs.snom.SpotBugsPlugin;
import com.github.spotbugs.snom.SpotBugsTask;
import dev.gradle.toolkit.pluginsupport.Prerequisites;
import org.gradle.api.Plugin;
import org.gradle.api.Project;

import java.util.Locale;

/**
 * Analyzes compiled classes with SpotBugs.
 */
public final class StaticAnalysisPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        Prerequisites.warnWithoutJava(project, "static-analysis");
        StaticAnalysisExtension extension =
                project.getExtensions().create("staticAnalysis", StaticAnalysisExtension.class);
        extension.getEffort().convention("default");
        extension.getReportLevel().convention("medium");
        extension.getSpotbugsVersion().convention("4.10.5");
        project.getPluginManager().withPlugin("java", plugin -> {
            project.getPluginManager().apply(SpotBugsPlugin.class);
            SpotBugsExtension spotbugs = project.getExtensions().getByType(SpotBugsExtension.class);
            spotbugs.getToolVersion().set(extension.getSpotbugsVersion());
            spotbugs.getEffort().set(extension.getEffort().map(name -> Effort.valueOf(name.toUpperCase(Locale.ROOT))));
            spotbugs.getReportLevel().set(
                    extension.getReportLevel().map(name -> Confidence.valueOf(name.toUpperCase(Locale.ROOT))));
            spotbugs.getExcludeFilter().set(extension.getExcludeFilter());
            project.getTasks().withType(SpotBugsTask.class).configureEach(
                    task -> task.getReports().maybeCreate("html").getRequired().set(true));
        });
    }
}
