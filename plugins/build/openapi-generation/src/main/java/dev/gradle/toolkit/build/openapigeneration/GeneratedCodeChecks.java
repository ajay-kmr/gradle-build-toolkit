package dev.gradle.toolkit.build.openapigeneration;

import org.gradle.api.Project;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.FileCollection;
import org.gradle.api.plugins.quality.Checkstyle;
import org.gradle.api.plugins.quality.Pmd;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.tasks.SourceSetContainer;
import org.gradle.api.tasks.SourceTask;
import org.gradle.testing.jacoco.tasks.JacocoReportBase;

import java.nio.file.Path;
import java.util.List;

/**
 * Keeps generated code out of the checks for the project's own code.
 */
final class GeneratedCodeChecks {
    private GeneratedCodeChecks() {
    }

    /**
     * Leaves the generated code out of Checkstyle, PMD, SpotBugs and JaCoCo, as far as the project uses them.
     *
     * @param basePackages the packages that contain the generated ones
     */
    static void leaveOut(Project project, List<String> basePackages) {
        project.getTasks().withType(Checkstyle.class).configureEach(task -> leaveOutSources(project, task));
        project.getTasks().withType(Pmd.class).configureEach(task -> leaveOutSources(project, task));

        // The other tools read classes, which lie in one directory with the project's own.
        List<String> classes = basePackages.stream().map(base -> base.replace('.', '/'))
                .flatMap(base -> OpenapiGenerationPlugin.PACKAGES.stream().map(name -> base + "/" + name + "/*.class"))
                .toList();
        project.getTasks().withType(JacocoReportBase.class).configureEach(task -> {
            FileCollection all = project.files(List.copyOf(task.getClassDirectories().getFrom()));
            task.getClassDirectories().setFrom(all.getAsFileTree().matching(files -> files.exclude(classes)));
        });
        project.getPluginManager().withPlugin("com.github.spotbugs", plugin -> {
            SourceSet main = project.getExtensions().getByType(SourceSetContainer.class)
                    .getByName(SourceSet.MAIN_SOURCE_SET_NAME);
            // By name, because the consumer brings the SpotBugs plugin and its classes may not be visible here.
            project.getTasks().named(main.getTaskName("spotbugs", null)).configure(task -> {
                FileCollection all = main.getOutput().getClassesDirs();
                FileCollection own = all.getAsFileTree().matching(
                        files -> files.include("**/*.class").exclude(classes));
                task.setProperty("classes", own);
                // SpotBugs fails without classes, but a library may consist of a generated client only.
                task.onlyIf("the project has classes of its own", spec -> !own.isEmpty());
                // SpotBugs still has to know the generated types that the project's own code uses.
                ((ConfigurableFileCollection) task.property("auxClassPaths")).from(all);
            });
        });
    }

    private static void leaveOutSources(Project project, SourceTask task) {
        Path generated = project.getLayout().getBuildDirectory().dir(OpenapiGenerationPlugin.OUTPUT_DIRECTORY).get()
                .getAsFile().toPath();
        task.exclude(file -> file.getFile().toPath().startsWith(generated));
    }
}
