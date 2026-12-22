package dev.gradle.toolkit.build.buildperformance;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.provider.Provider;
import org.gradle.build.event.BuildEventsListenerRegistry;

import javax.inject.Inject;

/**
 * Records how long each task takes.
 */
public abstract class BuildPerformancePlugin implements Plugin<Project> {
    /**
     * Called by Gradle.
     */
    @Inject
    protected abstract BuildEventsListenerRegistry getEvents();

    @Override
    public void apply(Project project) {
        // One service covers the whole build, however many projects apply the plugin.
        Provider<TaskTimings> timings = project.getGradle().getSharedServices().registerIfAbsent(
                "buildPerformance", TaskTimings.class, spec -> spec.getParameters().getReportFile().set(
                        project.getIsolated().getRootProject().getProjectDirectory()
                                .file("build/reports/build-performance/tasks.json")));
        getEvents().onTaskCompletion(timings);
    }
}
