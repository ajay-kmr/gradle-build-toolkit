package dev.gradle.toolkit.utilities.fileoperations;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.plugins.ExtraPropertiesExtension;

/**
 * Makes the file task types available by their simple names.
 */
public final class FileOperationsPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        ExtraPropertiesExtension names = project.getExtensions().getExtraProperties();
        names.set("CopyInto", CopyInto.class);
        names.set("ReplaceTokens", ReplaceTokens.class);
        names.set("ChecksumFiles", ChecksumFiles.class);
        project.getTasks().withType(ReplaceTokens.class).configureEach(task -> {
            task.getBeginToken().convention("@");
            task.getEndToken().convention("@");
        });
        project.getTasks().withType(ChecksumFiles.class).configureEach(task -> {
            task.getAlgorithm().convention("SHA-256");
            task.getFileName().convention(task.getAlgorithm().map(name -> name.replace("-", "") + "SUMS"));
        });
    }
}
