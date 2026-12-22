package dev.gradle.toolkit.documentation.apidocumentation;

import dev.gradle.toolkit.pluginsupport.Prerequisites;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.tasks.javadoc.Javadoc;
import org.gradle.external.javadoc.StandardJavadocDocletOptions;

/**
 * Configures Javadoc and packages it.
 */
public final class ApiDocumentationPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        Prerequisites.warnWithoutJava(project, "api-documentation");
        ApiDocumentationExtension extension =
                project.getExtensions().create("apiDocumentation", ApiDocumentationExtension.class);
        extension.getFailOnWarning().convention(false);
        extension.getTitle().convention(project.provider(() -> project.getName() + " " + project.getVersion() + " API"));
        project.getPluginManager().withPlugin("java", plugin -> {
            project.getExtensions().getByType(JavaPluginExtension.class).withJavadocJar();
            project.getTasks().withType(Javadoc.class).configureEach(task -> {
                task.setTitle(extension.getTitle().get());
                StandardJavadocDocletOptions options = (StandardJavadocDocletOptions) task.getOptions();
                options.setEncoding("UTF-8");
                options.setCharSet("UTF-8");
                options.setDocEncoding("UTF-8");
                options.noTimestamp(true);
                options.links(extension.getLinks().get().toArray(new String[0]));
                if (extension.getFailOnWarning().get()) {
                    options.addBooleanOption("Werror", true);
                }
            });
        });
    }
}
