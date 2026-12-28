package dev.gradle.toolkit.processutils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisabledOnOs(OS.WINDOWS)
@Timeout(60)
class ServiceRunnerTest {
    @TempDir
    Path dir;

    private final List<String> messages = new CopyOnWriteArrayList<>();

    private ServiceSpec service(String name, String script, boolean required) {
        return new ServiceSpec(name, List.of("sh", "-c", script), dir, Map.of("NAME", name), required);
    }

    private ServiceRunner runner(Duration restartAfter, ServiceSpec... services) {
        return new ServiceRunner(List.of(services), restartAfter, Duration.ofSeconds(10), messages::add);
    }

    private static final String WAITS = "trap 'echo x > $NAME.stopped; exit 0' TERM; echo x >> $NAME.starts; sleep 50 & wait";

    private void await(String file, int lines) throws Exception {
        while (!Files.exists(dir.resolve(file)) || Files.readAllLines(dir.resolve(file)).size() < lines) {
            Thread.sleep(20);
        }
    }

    @Test
    void requiredServiceThatEndsAtOnceStopsTheOthers() throws Exception {
        var runner = runner(Duration.ofMinutes(1), service("web", WAITS, false),
                service("app", "while [ ! -f web.starts ]; do sleep 0.1; done; exit 3", true));
        assertEquals(3, runner.run());
        assertTrue(Files.exists(dir.resolve("web.stopped")));
    }

    @Test
    void othersGoOnWithoutAnOptionalService() throws Exception {
        var runner = runner(Duration.ofMinutes(1), service("app", WAITS, true), service("web", "exit 1", false));
        var result = CompletableFuture.supplyAsync(() -> run(runner));
        while (messages.isEmpty()) {
            Thread.sleep(20);
        }
        assertTrue(messages.get(0).contains("The web has ended right after its start"));
        assertFalse(result.isDone());
        runner.stop(Duration.ZERO);
        result.join();
        assertTrue(Files.exists(dir.resolve("app.stopped")));
    }

    @Test
    void serviceThatLastedIsStartedAgain() throws Exception {
        var runner = runner(Duration.ZERO, service("app", "echo x >> $NAME.starts; exit 4", true));
        var result = CompletableFuture.supplyAsync(() -> run(runner));
        await("app.starts", 2);
        runner.stop(Duration.ZERO);
        result.join();
        assertTrue(messages.contains("The app has ended (code 4). It is started again."));
    }

    @Test
    void serviceStoppedByNameIsNotStartedAgainAndTheOthersGoOn() throws Exception {
        var runner = runner(Duration.ZERO, service("app", WAITS, true), service("web", WAITS, false));
        var result = CompletableFuture.supplyAsync(() -> run(runner));
        await("app.starts", 1);
        await("web.starts", 1);
        runner.stop(List.of("app"));
        assertTrue(Files.exists(dir.resolve("app.stopped")));
        while (!messages.contains("The app was stopped.")) {
            Thread.sleep(20);
        }
        assertFalse(result.isDone());
        assertFalse(Files.exists(dir.resolve("web.stopped")));
        runner.stop(List.of("web"));
        assertEquals(0, result.join());
        assertEquals(1, Files.readAllLines(dir.resolve("app.starts")).size());
    }

    @Test
    void patienceLetsAServiceEndByItself() throws Exception {
        var runner = runner(Duration.ofMinutes(1),
                service("app", "trap 'echo x > killed' TERM; echo x > app.starts; sleep 1; echo x > finished", true));
        var result = CompletableFuture.supplyAsync(() -> run(runner));
        await("app.starts", 1);
        runner.stop(Duration.ofSeconds(20));
        result.join();
        assertTrue(Files.exists(dir.resolve("finished")));
        assertFalse(Files.exists(dir.resolve("killed")));
    }

    @Test
    void textHidesArgumentsAndEnvironment() {
        assertEquals("ServiceSpec[app]", service("app", "secret", true).toString());
    }

    private static int run(ServiceRunner runner) {
        try {
            return runner.run();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
