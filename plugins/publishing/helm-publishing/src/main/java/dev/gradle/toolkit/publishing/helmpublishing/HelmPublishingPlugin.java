package dev.gradle.toolkit.publishing.helmpublishing;

import dev.gradle.toolkit.yamlutils.Yaml;
import dev.gradle.toolkit.yamlutils.YamlParseException;
import io.github.build.extensions.oss.gradle.plugins.helm.HelmPlugin;
import io.github.build.extensions.oss.gradle.plugins.helm.command.tasks.AbstractHelmCommandTask;
import io.github.build.extensions.oss.gradle.plugins.helm.command.tasks.HelmPackage;
import io.github.build.extensions.oss.gradle.plugins.helm.dsl.HelmChart;
import io.github.build.extensions.oss.gradle.plugins.helm.dsl.HelmExtension;
import org.gradle.api.GradleException;
import org.gradle.api.NamedDomainObjectContainer;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.file.RegularFile;
import org.gradle.api.plugins.ExtensionAware;
import org.gradle.api.provider.Provider;

import java.time.Duration;
import java.util.Map;

/**
 * Lints, packages and pushes a Helm chart.
 */
public final class HelmPublishingPlugin implements Plugin<Project> {
    private static final String MAIN_CHART = "main";

    @Override
    public void apply(Project project) {
        HelmPublishingExtension extension =
                project.getExtensions().create("helmPublishing", HelmPublishingExtension.class);
        extension.getExecutable().convention("helm");
        extension.getChartDirectory().convention(project.getLayout().getProjectDirectory().dir("src/main/helm"));
        extension.getAllowPush().convention(false);
        extension.getTimeoutSeconds().convention(300L);

        project.getPluginManager().apply(HelmPlugin.class);
        HelmExtension helm = project.getExtensions().getByType(HelmExtension.class);
        helm.getExecutable().convention(extension.getExecutable());
        HelmChart chart = charts(helm).maybeCreate(MAIN_CHART);
        chart.getSourceDir().convention(extension.getChartDirectory());
        // Upstream names the chart after the Gradle project. Chart.yaml is what Helm itself goes by.
        Provider<RegularFile> description = chart.getSourceDir().file("Chart.yaml");
        chart.getChartName().convention(field(project, description, "name").orElse(project.getName()));
        chart.getChartVersion().convention(extension.getChartVersion().orElse(field(project, description, "version")));

        project.getTasks().withType(AbstractHelmCommandTask.class).configureEach(
                task -> task.getTimeout().convention(extension.getTimeoutSeconds().map(Duration::ofSeconds)));
        project.getTasks().withType(HelmPackage.class).configureEach(
                task -> task.getAppVersion().convention(extension.getAppVersion()));
        project.getTasks().register("helmLint", task -> {
            task.setGroup("verification");
            task.setDescription("Checks the Helm chart.");
            task.dependsOn("helmLintMainChart");
        });
        project.getTasks().register("helmPush", HelmPush.class, task -> {
            task.setGroup("publishing");
            task.setDescription("Pushes the packaged Helm chart to an OCI registry.");
            task.dependsOn("helmPackageMainChart");
            task.getChartPackage().set(chart.getPackageFile());
            task.getExecutable().set(helm.getExecutable());
            task.getRegistry().set(extension.getRegistry());
            task.getAllowPush().set(extension.getAllowPush());
            task.getTimeoutSeconds().set(extension.getTimeoutSeconds());
        });
    }

    @SuppressWarnings("unchecked")
    private static NamedDomainObjectContainer<HelmChart> charts(HelmExtension helm) {
        return (NamedDomainObjectContainer<HelmChart>) ((ExtensionAware) helm).getExtensions().getByName("charts");
    }

    private static Provider<String> field(Project project, Provider<RegularFile> chartYaml, String name) {
        return project.getProviders().fileContents(chartYaml).getAsText().map(text -> {
            try {
                Object value = Yaml.parse(text, "Chart.yaml") instanceof Map<?, ?> fields ? fields.get(name) : null;
                return value == null ? null : value.toString();
            } catch (YamlParseException e) {
                throw new GradleException(e.getMessage(), e);
            }
        });
    }
}
