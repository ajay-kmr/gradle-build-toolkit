package dev.gradle.toolkit.testing.integrationtest;

import dev.gradle.toolkit.pluginsupport.Prerequisites;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.artifacts.ConfigurationContainer;
import org.gradle.api.plugins.JavaPlugin;
import org.gradle.api.plugins.jvm.JvmTestSuite;
import org.gradle.testing.base.TestingExtension;

/**
 * Adds an integration test suite.
 */
public final class IntegrationTestPlugin implements Plugin<Project> {
    private static final String SUITE = "integrationTest";

    @Override
    public void apply(Project project) {
        Prerequisites.warnWithoutJava(project, "integration-test");
        project.getPluginManager().withPlugin("java", plugin -> {
            project.getExtensions().getByType(TestingExtension.class).getSuites()
                    .register(SUITE, JvmTestSuite.class, suite -> {
                        suite.getDependencies().getImplementation().add(suite.getDependencies().project());
                        suite.getTargets().configureEach(target -> target.getTestTask().configure(test -> {
                            test.setDescription("Runs the integration tests.");
                            test.shouldRunAfter(project.getTasks().named(JavaPlugin.TEST_TASK_NAME));
                        }));
                    });
            ConfigurationContainer configurations = project.getConfigurations();
            configurations.named(SUITE + "Implementation", c -> c.extendsFrom(
                    configurations.getByName(JavaPlugin.TEST_IMPLEMENTATION_CONFIGURATION_NAME)));
            configurations.named(SUITE + "RuntimeOnly", c -> c.extendsFrom(
                    configurations.getByName(JavaPlugin.TEST_RUNTIME_ONLY_CONFIGURATION_NAME)));
            project.getTasks().named("check", check -> check.dependsOn(project.getTasks().named(SUITE)));
        });
    }
}
