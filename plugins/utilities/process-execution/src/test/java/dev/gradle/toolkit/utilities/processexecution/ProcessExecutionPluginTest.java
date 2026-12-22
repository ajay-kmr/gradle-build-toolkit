package dev.gradle.toolkit.utilities.processexecution;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProcessExecutionPluginTest {
    @TempDir
    Path dir;

    @Test
    void passesLiteralArgumentsAndAcceptsExitCode() {
        TestBuild build = TestBuild.in(dir);
        Path tool = build.stubExecutable("tool", "printf 'out:%s' \"$MODE\"; exit 3");
        build.apply("process-execution", """
                tasks.register('tool', RunProcess) {
                    executable = '%s'
                    arguments = ['a b', '$HOME; rm x']
                    environment = [MODE: 'fast']
                    allowedExitCodes = [0, 3]
                    outputFile = layout.buildDirectory.file('out.txt')
                }
                """.formatted(tool)).runReusingCache("tool");
        assertTrue(build.read("stubs/tool.args").startsWith("a b\n$HOME; rm x\n"));
        assertEquals("out:fast", build.read("build/out.txt"));
    }

    @Test
    void stopsAfterTimeout() {
        TestBuild build = TestBuild.in(dir).apply("process-execution", """
                tasks.register('slow', RunProcess) {
                    executable = 'sleep'
                    arguments = ['60']
                    timeoutSeconds = 1
                }
                """);
        assertTrue(build.fail("slow").getOutput().contains("'sleep' did not finish within 1 seconds"));
    }
}
