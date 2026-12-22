package dev.gradle.toolkit.dependency.dependencypolicy;

import dev.gradle.toolkit.pluginsupport.Prerequisites;
import org.gradle.api.GradleException;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.artifacts.Dependency;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.provider.Provider;

import java.util.List;
import java.util.Set;

/**
 * Checks resolved dependencies against a policy.
 */
public final class DependencyPolicyPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        Prerequisites.warnWithoutJava(project, "dependency-policy");
        DependencyPolicyExtension extension =
                project.getExtensions().create("dependencyPolicy", DependencyPolicyExtension.class);
        extension.getConfigurations().convention(List.of("compileClasspath", "runtimeClasspath"));
        extension.getAllowDynamicVersions().convention(false);
        extension.getAllowSnapshots().convention(false);
        extension.getBom().convention(project.getProviders().gradleProperty("toolkitBom"));
        extension.getFailOnUnmanaged().convention(false);
        project.getPluginManager().withPlugin("java", plugin -> {
            addBom(project, extension);
            var check = project.getTasks().register("checkDependencyPolicy", CheckDependencyPolicy.class, task -> {
                task.setGroup("verification");
                task.setDescription("Checks resolved dependencies for banned modules and versions.");
                for (String name : extension.getConfigurations().get()) {
                    task.getRoots().put(name, project.getConfigurations().named(name)
                            .flatMap(c -> c.getIncoming().getResolutionResult().getRootComponent()));
                }
                task.getBannedModules().set(extension.getBannedModules());
                task.getAllowDynamicVersions().set(extension.getAllowDynamicVersions());
                task.getAllowSnapshots().set(extension.getAllowSnapshots());
                task.getBom().set(extension.getBom());
                task.getBomExceptions().set(extension.getBomExceptions());
                task.getFailOnUnmanaged().set(extension.getFailOnUnmanaged());
                task.getReportFile().set(
                        project.getLayout().getBuildDirectory().file("reports/dependency-policy/result.txt"));
            });
            project.getTasks().named("check", task -> task.dependsOn(check));
        });
    }

    /**
     * Libraries also need it in their API, or their consumers would see dependencies without a version.
     */
    private static void addBom(Project project, DependencyPolicyExtension extension) {
        Provider<List<Dependency>> platform = extension.getBom()
                .map(bom -> List.<Dependency>of(project.getDependencies().platform(requireCoordinates(bom))))
                .orElse(List.of());
        project.getExtensions().getByType(JavaPluginExtension.class).getSourceSets().all(sourceSet -> {
            Set<String> names = Set.of(sourceSet.getApiConfigurationName(),
                    sourceSet.getImplementationConfigurationName(), sourceSet.getAnnotationProcessorConfigurationName());
            project.getConfigurations().matching(configuration -> names.contains(configuration.getName()))
                    .configureEach(configuration -> configuration.getDependencies().addAllLater(platform));
        });
    }

    private static String requireCoordinates(String bom) {
        if (!bom.matches("[^:\\s]+:[^:\\s]+:[^:\\s+\\[\\](),]+")) {
            throw new GradleException("The BOM is '" + bom + "', but it must be group:name:version with a fixed version. "
                    + "Correct toolkitSettings.bom or dependencyPolicy.bom.");
        }
        return bom;
    }
}
