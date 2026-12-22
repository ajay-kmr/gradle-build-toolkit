package dev.gradle.toolkit.project.propertiesextractor;

import dev.gradle.toolkit.propertiesutils.PropertySelector;
import org.gradle.api.Plugin;
import org.gradle.api.Project;

import java.util.Locale;

/**
 * Extracts selected properties from files.
 */
public final class PropertiesExtractorPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        PropertiesExtractorExtension extension =
                project.getExtensions().create("propertiesExtractor", PropertiesExtractorExtension.class);
        extension.getSensitiveKeys().convention(PropertySelector.SENSITIVE_KEYS);
        extension.getFormat().convention(OutputFormat.PROPERTIES);
        extension.getOutputFile().convention(project.getLayout().getBuildDirectory().file(extension.getFormat()
                .map(format -> "extracted/extracted." + format.name().toLowerCase(Locale.ROOT))));
        project.getTasks().register("extractProperties", ExtractProperties.class, task -> {
            task.setGroup("build");
            task.setDescription("Extracts selected properties from the configured files.");
            task.getSources().from(extension.getSources());
            task.getIncludes().set(extension.getIncludes());
            task.getExcludes().set(extension.getExcludes());
            task.getSensitiveKeys().set(extension.getSensitiveKeys());
            task.getFormat().set(extension.getFormat());
            task.getOutputFile().set(extension.getOutputFile());
        });
    }
}
