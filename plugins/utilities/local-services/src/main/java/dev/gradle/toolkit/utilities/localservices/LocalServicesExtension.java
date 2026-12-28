package dev.gradle.toolkit.utilities.localservices;

import org.gradle.api.Action;
import org.gradle.api.GradleException;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.ProjectLayout;
import org.gradle.api.model.ObjectFactory;
import org.gradle.api.provider.Property;

import javax.inject.Inject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** The services of the project on this machine. */
public abstract class LocalServicesExtension {
    private final List<ServiceOptions> services = new ArrayList<>();
    private final ObjectFactory objects;
    private final ProjectLayout layout;
    private Consumer<ServiceOptions> added = service -> { };

    /** Creates the extension. */
    @Inject
    public LocalServicesExtension(ObjectFactory objects, ProjectLayout layout) {
        this.objects = objects;
        this.layout = layout;
    }

    /** Where the running services are noted. */
    public abstract DirectoryProperty getRunDirectory();

    /** How long a service must have run to be started again by startLocal when it ends. */
    public abstract Property<Long> getRestartAfterSeconds();

    /** How long a service may take to stop before it is killed. */
    public abstract Property<Long> getStopTimeoutSeconds();

    /** What startLocal says at the start, such as the address to open. */
    public abstract Property<String> getStartMessage();

    /** A program of the project that uses LocalServices of process-utils, instead of the settings of this block. */
    public abstract Property<String> getMainClass();

    /** The classpath of {@link #getMainClass()}. */
    public abstract ConfigurableFileCollection getClasspath();

    /** Adds a service. They start in the order in which they are added. */
    public void service(String name, Action<? super ServiceOptions> action) {
        ServiceOptions service = objects.newInstance(ServiceOptions.class, name);
        service.getDescription().convention("the service " + name);
        service.getDirectory().convention(layout.getProjectDirectory());
        service.getOptional().convention(false);
        service.getShared().convention(false);
        services.add(service);
        added.accept(service);
        action.execute(service);
    }

    void whenAdded(Consumer<ServiceOptions> consumer) {
        added = consumer;
    }

    /** Null if the project has a program of its own. */
    DeclaredServices declared() {
        if (getMainClass().isPresent()) {
            return null;
        }
        if (services.isEmpty()) {
            throw new GradleException("localServices has no service. Add one: service('app') { command = ['java', '-jar', 'app.jar'] }");
        }
        return new DeclaredServices(new ArrayList<>(services.stream().map(service -> {
            if (service.getCommand().get().isEmpty()) {
                throw new GradleException("localServices: the service '" + service.getName() + "' has no command");
            }
            return new DeclaredServices.Service(service.getName(), List.copyOf(service.getCommand().get()),
                    service.getDirectory().get().getAsFile().getPath(), Map.copyOf(service.getEnvironment().get()),
                    service.getPort().getOrElse(0), service.getOptional().get(), service.getShared().get(),
                    Map.copyOf(service.getRequiredFiles().get()));
        }).toList()), getRunDirectory().get().getAsFile().getPath(), getRestartAfterSeconds().get(), getStopTimeoutSeconds().get(),
                getStartMessage().getOrElse(""));
    }
}
