package dev.gradle.toolkit.utilities.localservices;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisabledOnOs(OS.WINDOWS)
@Timeout(240)
class LocalServicesPluginTest {
    @TempDir
    Path dir;

    private static final String SERVICES = """
            localServices {
                startMessage = 'Open it'
                service('app') {
                    description = 'the application'
                    command = ['sh', '-c', 'echo "$MODE" > app.started; sleep 100 & wait']
                    directory = file('app')
                    environment = [MODE: 'secret-word']
                }
                service('web-site') {
                    command = ['sh', '-c', 'echo x > web.started; sleep 100 & wait']
                }
                service('model') {
                    command = ['model']
                    optional = true
                    requiredFiles = ['model/installed': 'run install-model']
                }
            }
            """;

    private void await(TestBuild build, String... files) throws InterruptedException {
        for (String file : files) {
            while (!Files.exists(build.path(file))) {
                Thread.sleep(100);
            }
        }
    }

    @Test
    void startsShowsAndStopsServices() throws Exception {
        TestBuild build = TestBuild.in(dir).apply("local-services", SERVICES).file("app/x", "");
        String nothing = build.runReusingCache("statusLocal").getOutput();
        assertTrue(nothing.contains("SERVICE   STATUS"), nothing);
        assertTrue(build.run("stopLocal").getOutput().contains("Everything is already stopped."));

        CompletableFuture<String> start = CompletableFuture.supplyAsync(() -> build.run("startLocal").getOutput());
        await(build, "app/app.started", "web.started");
        assertEquals("secret-word\n", build.read("app/app.started"));
        assertTrue(build.run("statusLocal").getOutput().matches("(?s).*app +RUNNING.*web-site +RUNNING.*model +STOPPED.*"));

        assertTrue(build.run("stopApp").getOutput().contains("The app has stopped."));
        assertFalse(start.isDone());
        assertTrue(build.run("stopLocal").getOutput().contains("The web-site has stopped."));
        String output = start.get();
        assertTrue(output.contains("Open it"), output);
        assertTrue(output.contains("model/installed: run install-model. The rest starts without the model"), output);
        assertFalse(output.contains("secret-word"), output);
    }

    @Test
    void aFailureNamesWhatIsMissing() {
        TestBuild build = TestBuild.in(dir).apply("local-services", SERVICES);
        assertTrue(build.fail("startModel").getOutput().contains("ERROR: the model needs "));
        build.apply("local-services", "localServices { service('app') { } }");
        assertTrue(build.fail("startLocal").getOutput().contains("the service 'app' has no command"));
        build.apply("local-services", "");
        assertTrue(build.fail("startLocal").getOutput().contains("localServices has no service"));
        build.apply("local-services", "localServices { service('../x') { } }");
        assertTrue(build.fail("help").getOutput().contains("not a name for a service"));
    }

    @Test
    void usesAProgramOfTheProject() {
        TestBuild build = TestBuild.in(dir).apply("core:java,local-services", """
                localServices {
                    mainClass = 'demo.Start'
                    classpath.from(sourceSets.main.runtimeClasspath)
                    service('app') { description = 'the application' }
                }
                """).file("src/main/java/demo/Start.java", """
                package demo;
                class Start {
                    public static void main(String[] arguments) {
                        System.out.println("own program: " + String.join(" ", arguments));
                    }
                }
                """);
        assertTrue(build.runReusingCache("startApp").getOutput().contains("own program: app --stop-with-input"));
        assertTrue(build.run("stopApp").getOutput().contains("own program: stop app"));
        assertTrue(build.run("tasks", "--group", "local services").getOutput().contains("startApp - Starts only the application."));
    }
}
