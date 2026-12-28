package dev.gradle.toolkit.processutils;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisabledOnOs(OS.WINDOWS)
@Timeout(60)
class LocalServicesTest {
    @TempDir
    Path dir;

    private final List<String> messages = new CopyOnWriteArrayList<>();
    private int appPort;
    private int webPort;
    private ServiceRunner runner;
    private CompletableFuture<Integer> result;

    @BeforeEach
    void findPorts() throws IOException {
        try (ServerSocket a = new ServerSocket(0); ServerSocket b = new ServerSocket(0)) {
            appPort = a.getLocalPort();
            webPort = b.getLocalPort();
        }
    }

    @AfterEach
    void stop() {
        if (runner != null) {
            runner.stop(Duration.ZERO);
            result.join();
        }
    }

    private LocalService service(String name) {
        return new LocalService(name, () -> new ServiceSpec(name, List.of("sh", "-c", "echo x >> $NAME.starts; sleep 50 & wait"), dir,
                Map.of("NAME", name), true));
    }

    private Path run() {
        return dir.resolve("run");
    }

    private LocalServices services(LocalService... services) {
        return new LocalServices(List.of(services), run(), messages::add).restartAfter(Duration.ZERO).startMessage("Open it");
    }

    private void start(LocalServices services, String what) throws Exception {
        runner = services.prepare(what);
        result = CompletableFuture.supplyAsync(() -> {
            try {
                return runner.run();
            } catch (IOException | InterruptedException e) {
                throw new IllegalStateException(e);
            }
        });
        for (String name : runner.names()) {
            while (starts(name) == 0) {
                Thread.sleep(20);
            }
        }
    }

    private int starts(String name) throws IOException {
        Path file = dir.resolve(name + ".starts");
        return Files.exists(file) ? Files.readAllLines(file).size() : 0;
    }

    private ServerSocket listen(int port) throws IOException {
        return new ServerSocket(port, 5, InetAddress.getByName("127.0.0.1"));
    }

    private String status(LocalServices services, String name) {
        messages.clear();
        services.status();
        return messages.stream().filter(m -> m.startsWith(name + " ")).findFirst().orElseThrow();
    }

    private static String refusal(LocalServices services, String what) {
        return assertThrows(LocalServiceException.class, () -> services.prepare(what)).getMessage();
    }

    @Test
    void anotherProcessStopsOneOrAll() throws Exception {
        LocalServices services = services(service("app").port(appPort), service("web").port(webPort));
        start(services, "all");
        assertTrue(messages.contains("Open it"));
        try (RunningServices running = RunningServices.register(run(), runner.names())) {
            running.obey(runner);
            assertTrue(refusal(services, "app").contains("run stopApp"));

            services.stop("app");
            assertTrue(messages.contains("The app has stopped."));
            assertFalse(result.isDone());

            // Another start program runs it now: this one leaves it and the request alone
            try (RunningServices other = RunningServices.register(run(), List.of("app"))) {
                Files.writeString(run().resolve("app.stop"), "");
                Thread.sleep(1000);
                assertTrue(Files.exists(run().resolve("app.stop")));
                assertTrue(Files.exists(run().resolve("app.pid")));
            }

            messages.clear();
            services.stop("all");
            assertTrue(messages.contains("The web has stopped."));
            assertTrue(messages.stream().noneMatch(m -> m.contains("The app")), messages.toString());
            assertEquals(0, result.get());
        }
        // Each would have been started again if it had ended by itself
        assertEquals(1, starts("app"));
        assertEquals(1, starts("web"));
        try (var left = Files.list(run())) {
            assertEquals(0, left.count());
        }
    }

    @Test
    void stopsNothingThatItDidNotStart() throws Exception {
        LocalServices services = services(service("app").port(appPort), service("model").port(webPort).shared());
        Files.createDirectories(run());
        // The number is in use, but by a program that started at another time
        Files.writeString(run().resolve("app.pid"), ProcessHandle.current().pid() + " 1000");
        services.stop("app");
        assertTrue(messages.contains("The app is already stopped."));
        services.stop("all");
        assertTrue(messages.contains("Everything is already stopped."));
        try (ServerSocket model = listen(webPort)) {
            services.stop("all");
            assertTrue(messages.stream().anyMatch(m -> m.startsWith("note: the model on port " + model.getLocalPort())));
            assertThrows(LocalServiceException.class, () -> services.stop("model"));
        }
        try (ServerSocket app = listen(appPort)) {
            assertTrue(assertThrows(LocalServiceException.class, () -> services.stop("all")).getMessage().contains("the app on port " + app.getLocalPort()));
        }
        assertThrows(LocalServiceException.class, () -> services.stop("nonsense"));
    }

    @Test
    void startsWithoutWhatIsOptionalSharedOrElsewhere() throws Exception {
        LocalService missing = new LocalService("extra", () -> {
            throw new LocalServiceException("extra is not installed");
        });
        assertEquals("extra is not installed", refusal(services(service("app"), missing), "all"));
        LocalServices services = services(service("app"), missing.optional(), service("model").port(webPort).shared(),
                service("remote").unavailable("remote is on another machine"));
        try (ServerSocket model = listen(webPort)) {
            assertEquals(List.of("app"), services.prepare("all").names());
            assertTrue(messages.contains("note: extra is not installed. The rest starts without the extra"));
            assertTrue(messages.contains("The model that already runs on port " + model.getLocalPort() + " is used."));
            assertTrue(refusal(services, "model").contains("already in use"));
        }
        assertEquals("extra is not installed", refusal(services, "extra"));
        assertEquals("remote is on another machine", refusal(services, "remote"));
        assertTrue(refusal(services, "nonsense").contains("no service"));
    }

    @Test
    void refusesAPortInUseWithAdvice() throws Exception {
        try (ServerSocket used = listen(appPort)) {
            String refusal = refusal(services(service("app").port(appPort).portAdvice("Set PORT.")), "all");
            assertTrue(refusal.startsWith("port " + used.getLocalPort() + " is already in use"), refusal);
            assertTrue(refusal.endsWith("Set PORT."), refusal);
        }
    }

    @Test
    void showsWhatRuns() throws Exception {
        LocalServices services = services(service("app").port(appPort), service("worker"), service("remote").unavailable("elsewhere"));
        assertTrue(status(services, "app").matches("app +STOPPED +- +" + appPort + " +- +- +- +-"));
        assertTrue(status(services, "remote").matches("remote +STOPPED .* elsewhere"));
        try (RunningServices running = RunningServices.register(run(), List.of("app", "worker"))) {
            assertTrue(status(services, "app").contains(" STARTING "));
            assertTrue(status(services, "worker").contains(" RUNNING "));
            try (ServerSocket used = listen(appPort)) {
                String line = status(services, "app");
                // The process that listens is this one
                assertTrue(line.matches("app +RUNNING +" + ProcessHandle.current().pid() + " +" + used.getLocalPort()
                        + " +[0-9-]{10} [0-9:]{8} +\\d+m \\d+s +(\\d+ MB|-) +http://localhost:" + used.getLocalPort()), line);
            }
        }
        try (ServerSocket used = listen(appPort)) {
            assertTrue(status(services, "app").contains("not started by these commands"), "port " + used.getLocalPort());
        }
    }

    @Test
    void readsTheProcessFromNetstatOfWindows() {
        List<String> lines = List.of("  Proto  Local Address          Foreign Address        State           PID",
                "  TCP    127.0.0.1:8080         127.0.0.1:50123        ESTABLISHED     11",
                "  TCP    127.0.0.1:18080        0.0.0.0:0              LISTENING       12",
                "  TCP    [::1]:8080             [::]:0                 ABHÖREN         13");
        assertEquals(13, PortOwner.windows(lines, 8080).orElseThrow());
        assertTrue(PortOwner.windows(lines, 80).isEmpty());
    }

    @Test
    void namesAndTimes() {
        assertEquals("startMyApp", LocalServices.taskName("start", "my-app"));
        assertThrows(IllegalArgumentException.class, () -> service("../app"));
        assertThrows(IllegalArgumentException.class, () -> service("status"));
        assertThrows(IllegalArgumentException.class, () -> services(service("app"), service("app")));
        assertEquals("0m 5s", LocalServices.uptime(Duration.ofSeconds(5)));
        assertEquals("3h 5m", LocalServices.uptime(Duration.ofMinutes(185)));
        assertEquals("2d 3h", LocalServices.uptime(Duration.ofHours(51)));
    }
}
