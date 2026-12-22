package dev.gradle.toolkit.utilities.dataoperations;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.plugins.ExtraPropertiesExtension;

/**
 * Makes the JSON and YAML task types available by their simple names.
 */
public final class DataOperationsPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        ExtraPropertiesExtension names = project.getExtensions().getExtraProperties();
        names.set("ValidateData", ValidateData.class);
        names.set("MergeData", MergeData.class);
        names.set("ConvertData", ConvertData.class);
        project.getTasks().withType(ValidateData.class).configureEach(task -> {
            task.getReportFile().convention(
                    project.getLayout().getBuildDirectory().file("reports/data/" + task.getName() + ".txt"));
            task.getAllowBooleanWords().convention(false);
        });
        project.getTasks().withType(MergeData.class)
                .configureEach(task -> task.getAllowBooleanWords().convention(false));
        project.getTasks().withType(ConvertData.class)
                .configureEach(task -> task.getAllowBooleanWords().convention(false));
    }
}
