package dev.gradle.toolkit.utilities.localservices;

import dev.gradle.toolkit.processutils.LocalService;
import dev.gradle.toolkit.processutils.LocalServiceException;
import dev.gradle.toolkit.processutils.LocalServices;
import dev.gradle.toolkit.processutils.ServiceSpec;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/** The services as the build script describes them, and the program that starts and stops these. */
record DeclaredServices(List<Service> services, String runDirectory, long restartAfterSeconds, long stopTimeoutSeconds,
                        String startMessage) implements Serializable {
    /** One of them. The port is 0 if it has none. */
    record Service(String name, List<String> command, String directory, Map<String, String> environment, int port,
                   boolean optional, boolean shared, Map<String, String> requiredFiles) implements Serializable {
        private LocalService toLocalService() {
            LocalService service = new LocalService(name, this::prepare);
            if (port != 0) {
                service.port(port);
            }
            if (optional) {
                service.optional();
            }
            if (shared) {
                service.shared();
            }
            return service;
        }

        private ServiceSpec prepare() throws LocalServiceException {
            for (Map.Entry<String, String> file : requiredFiles.entrySet()) {
                if (!Files.exists(Path.of(directory).resolve(file.getKey()))) {
                    throw new LocalServiceException("the " + name + " needs " + Path.of(directory).resolve(file.getKey()) + ": " + file.getValue());
                }
            }
            return new ServiceSpec(name, command, Path.of(directory), environment, !optional);
        }
    }

    /** Reads the services from the standard input, which {@link LocalServicesTask} writes. */
    public static void main(String[] arguments) throws IOException, ClassNotFoundException, InterruptedException {
        // Not closed: its end is the request to stop
        DeclaredServices declared = (DeclaredServices) new ObjectInputStream(System.in).readObject();
        new LocalServices(declared.services.stream().map(Service::toLocalService).toList(), Path.of(declared.runDirectory), System.out::println)
                .restartAfter(Duration.ofSeconds(declared.restartAfterSeconds))
                .stopTimeout(Duration.ofSeconds(declared.stopTimeoutSeconds))
                .startMessage(declared.startMessage)
                .launch("local-services", arguments);
    }
}
