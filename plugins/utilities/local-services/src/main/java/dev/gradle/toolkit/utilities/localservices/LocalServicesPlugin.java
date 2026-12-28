package dev.gradle.toolkit.utilities.localservices;

import dev.gradle.toolkit.processutils.LocalServices;
import org.gradle.api.GradleException;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.tasks.TaskProvider;

import java.io.File;
import java.net.URISyntaxException;
import java.util.List;

/** Registers the tasks that start, stop and show the services of a project on this machine. */
public final class LocalServicesPlugin implements Plugin<Project> {
    private static final String GROUP = "local services";

    @Override
    public void apply(Project project) {
        LocalServicesExtension extension = project.getExtensions().create("localServices", LocalServicesExtension.class);
        extension.getRunDirectory().convention(project.getLayout().getProjectDirectory().dir(".gradle/local-services"));
        extension.getRestartAfterSeconds().convention(60L);
        extension.getStopTimeoutSeconds().convention(60L);
        project.getExtensions().getExtraProperties().set("ForegroundJavaTask", ForegroundJavaTask.class);

        register(project, extension, "startLocal", "Starts all services on this machine. Ctrl+C or stopLocal stops them.",
                LocalServices.STOP_WITH_INPUT);
        register(project, extension, "stopLocal", "Stops all services that were started with the start tasks.", "stop");
        register(project, extension, "statusLocal", "Shows which services run on this machine: process id, port, uptime, memory.", "status");
        extension.whenAdded(service -> {
            String name = service.getName();
            // Checked here too: the names of tasks are made from it
            if (!name.matches("[A-Za-z][A-Za-z0-9_-]*") || name.matches("all|stop|status|local")) {
                throw new GradleException("localServices: not a name for a service: '" + name + "'");
            }
            register(project, extension, LocalServices.taskName("start", name), "", name, LocalServices.STOP_WITH_INPUT)
                    .configure(task -> task.setDescription("Starts only " + service.getDescription().get() + "."));
            register(project, extension, LocalServices.taskName("stop", name), "", "stop", name)
                    .configure(task -> task.setDescription("Stops only " + service.getDescription().get() + ". The rest goes on."));
        });
    }

    private static TaskProvider<LocalServicesTask> register(Project project, LocalServicesExtension extension, String name,
            String description, String... arguments) {
        return project.getTasks().register(name, LocalServicesTask.class, task -> {
            task.setGroup(GROUP);
            task.setDescription(description);
            task.getMainClass().set(extension.getMainClass().orElse(DeclaredServices.class.getName()));
            task.getClasspath().from(project.provider(() -> extension.getMainClass().isPresent() ? extension.getClasspath() : ownClasspath()));
            task.getArguments().set(List.of(arguments));
            task.getDeclared().set(project.provider(extension::declared));
        });
    }

    /** This plugin and process-utils. */
    private static List<File> ownClasspath() {
        return List.of(location(LocalServicesPlugin.class), location(LocalServices.class));
    }

    private static File location(Class<?> type) {
        try {
            return new File(type.getProtectionDomain().getCodeSource().getLocation().toURI());
        } catch (URISyntaxException e) {
            throw new GradleException("Cannot find the JAR of " + type.getName(), e);
        }
    }
}
