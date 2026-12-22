package dev.gradle.toolkit.security.sbomgeneration;

import org.cyclonedx.gradle.CyclonedxDirectTask;
import org.cyclonedx.gradle.CyclonedxPlugin;
import org.gradle.api.Plugin;
import org.gradle.api.Project;

import java.util.List;

/**
 * Generates a CycloneDX bill of materials.
 */
public final class SbomGenerationPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        SbomGenerationExtension extension =
                project.getExtensions().create("sbomGeneration", SbomGenerationExtension.class);
        extension.getConfigurations().convention(List.of("runtimeClasspath"));
        extension.getOutputFile().convention(project.getLayout().getBuildDirectory().file("reports/sbom/bom.json"));
        project.getPluginManager().apply(CyclonedxPlugin.class);
        project.getTasks().withType(CyclonedxDirectTask.class).configureEach(task -> {
            task.getIncludeConfigs().set(extension.getConfigurations());
            task.getJsonOutput().set(extension.getOutputFile());
            task.getXmlOutput().unsetConvention();
            // A random serial number would change the file in every build.
            task.getIncludeBomSerialNumber().set(false);
        });
        project.getTasks().register("generateSbom", task -> {
            task.setGroup("build");
            task.setDescription("Generates a CycloneDX bill of materials.");
            task.dependsOn("cyclonedxDirectBom");
        });
    }
}
