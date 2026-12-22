package dev.gradle.toolkit.processutils;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Runs external processes. Call it only while a task executes, never while a build is configured.
 */
public final class ProcessRunner {
    private static final int SHOWN_ERROR_CHARACTERS = 2000;

    private ProcessRunner() {
    }

    /**
     * Runs a process to its end and captures its output. Arguments are left out of errors, since they may hold secrets.
     *
     * @throws ProcessFailedException if it cannot start, times out or ends with an exit code that is not allowed
     */
    public static ProcessOutput run(ProcessRequest request) throws ProcessFailedException, InterruptedException {
        String name = request.command().get(0);
        if (!Files.isDirectory(request.directory())) {
            throw new ProcessFailedException("Cannot start '" + name + "' because its working directory "
                    + request.directory() + " does not exist.", null);
        }
        ProcessBuilder builder = new ProcessBuilder(request.command()).directory(request.directory().toFile());
        builder.environment().putAll(request.environment());
        Process process;
        try {
            process = builder.start();
            process.getOutputStream().close();
        } catch (IOException e) {
            throw new ProcessFailedException("Cannot start '" + name + "'. Check that it is installed and on the PATH, "
                    + "or configure its full path. Cause: " + e.getMessage(), e);
        }
        CompletableFuture<String> output = read(process.getInputStream());
        CompletableFuture<String> error = read(process.getErrorStream());
        long deadline = System.nanoTime() + request.timeout().toNanos();
        try {
            // Waiting for the streams too covers children that outlive the process and keep them open.
            if (!process.waitFor(request.timeout().toNanos(), TimeUnit.NANOSECONDS)) {
                throw new TimeoutException();
            }
            CompletableFuture.allOf(output, error).get(Math.max(1, deadline - System.nanoTime()), TimeUnit.NANOSECONDS);
        } catch (TimeoutException e) {
            throw new ProcessFailedException("'" + name + "' did not finish within " + request.timeout().toSeconds()
                    + " seconds and was stopped. Increase the timeout if it needs longer.", e);
        } catch (ExecutionException e) {
            throw new ProcessFailedException("Cannot read the output of '" + name + "': " + e.getCause().getMessage(), e);
        } finally {
            List<ProcessHandle> children = process.descendants().toList();
            process.destroyForcibly();
            children.forEach(ProcessHandle::destroyForcibly);
        }
        int exitCode = process.exitValue();
        if (!request.allowedExitCodes().contains(exitCode)) {
            String detail = error.join().isBlank() ? output.join() : error.join();
            throw new ProcessFailedException("'" + name + "' ended with exit code " + exitCode + ".\n"
                    + detail.substring(Math.max(0, detail.length() - SHOWN_ERROR_CHARACTERS)).strip(), null);
        }
        return new ProcessOutput(exitCode, output.join(), error.join());
    }

    private static CompletableFuture<String> read(InputStream stream) {
        CompletableFuture<String> result = new CompletableFuture<>();
        Thread.ofVirtual().start(() -> {
            try (stream) {
                result.complete(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
            } catch (IOException e) {
                result.completeExceptionally(new UncheckedIOException(e));
            }
        });
        return result;
    }
}
