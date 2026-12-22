package dev.gradle.toolkit.testing.testfixtures;

import dev.gradle.toolkit.pluginsupport.Prerequisites;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.component.AdhocComponentWithVariants;
import org.gradle.api.component.ConfigurationVariantDetails;

/**
 * Enables Java test fixtures and keeps them out of publications.
 */
public final class TestFixturesPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        Prerequisites.warnWithoutJava(project, "test-fixtures");
        TestFixturesExtension extension =
                project.getExtensions().create("testFixtures", TestFixturesExtension.class);
        extension.getPublish().convention(false);
        project.getPluginManager().withPlugin("java", java -> {
            project.getPluginManager().apply("java-test-fixtures");
            AdhocComponentWithVariants component =
                    (AdhocComponentWithVariants) project.getComponents().getByName("java");
            for (String variant : new String[]{"testFixturesApiElements", "testFixturesRuntimeElements"}) {
                component.withVariantsFromConfiguration(project.getConfigurations().getByName(variant), details -> {
                    if (!extension.getPublish().get()) {
                        skip(details);
                    }
                });
            }
        });
    }

    private static void skip(ConfigurationVariantDetails details) {
        details.skip();
    }
}
