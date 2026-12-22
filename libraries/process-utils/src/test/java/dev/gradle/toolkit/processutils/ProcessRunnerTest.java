package dev.gradle.toolkit.processutils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisabledOnOs(OS.WINDOWS)
class ProcessRunnerTest {
    @TempDir
    Path dir;

    private ProcessOutput run(String... command) throws Exception {
        return ProcessRunner.run(ProcessRequest.of(List.of(command), dir, Duration.ofSeconds(20)));
    }

    @Test
    void passesArgumentsLiterally() throws Exception {
        assertEquals("a b;$HOME `x`|*", run("printf", "%s", "a b;$HOME `x`|*").output());
    }

    @Test
    void reportsExitCodeAndErrorWithoutArguments() {
        var e = assertThrows(ProcessFailedException.class, () -> run("sh", "-c", "echo broken >&2; exit 3", "s3cret"));
        assertTrue(e.getMessage().contains("exit code 3") && e.getMessage().contains("broken"));
        assertFalse(e.getMessage().contains("s3cret"));
    }

    @Test
    void acceptsAllowedExitCodeAndEnvironment() throws Exception {
        var request = new ProcessRequest(List.of("sh", "-c", "printf \"$X\"; exit 3"), dir, Map.of("X", "y"),
                Duration.ofSeconds(20), Set.of(0, 3));
        assertEquals(new ProcessOutput(3, "y", ""), ProcessRunner.run(request));
    }

    @Test
    void stopsAfterTimeoutIncludingChildren() {
        long start = System.nanoTime();
        var request = ProcessRequest.of(List.of("sh", "-c", "sleep 30; true"), dir, Duration.ofMillis(300));
        var e = assertThrows(ProcessFailedException.class, () -> ProcessRunner.run(request));
        assertTrue(e.getMessage().contains("did not finish"));
        assertTrue(Duration.ofNanos(System.nanoTime() - start).toSeconds() < 15);
    }

    @Test
    void namesMissingDirectory() {
        var request = ProcessRequest.of(List.of("true"), dir.resolve("gone"), Duration.ofSeconds(5));
        var e = assertThrows(ProcessFailedException.class, () -> ProcessRunner.run(request));
        assertTrue(e.getMessage().contains("working directory"));
    }

    @Test
    void namesMissingExecutable() {
        var e = assertThrows(ProcessFailedException.class, () -> run("no-such-tool-x"));
        assertTrue(e.getMessage().contains("no-such-tool-x"));
        assertThrows(IllegalArgumentException.class, () -> ProcessRequest.of(List.of(), dir, Duration.ofSeconds(1)));
    }
}
