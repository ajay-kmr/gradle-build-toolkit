package dev.gradle.toolkit.multirepo.process

import java.util.concurrent.TimeUnit

class ProcessRunner {
    private static final int MAX_CAPTURE_CHARS = 1_000_000
    /** How long to wait for remaining output after a process has ended. */
    private static final long OUTPUT_GRACE_MILLIS = 2000
    /** How long a stopped process may clean up, such as Git removing its lock files, before it is killed. */
    private static final long STOP_GRACE_MILLIS = 5000
    /** Set by Git for hooks. They would point Git at another repository, even with -C. */
    private static final List<String> GIT_REPOSITORY_VARIABLES = [
            'GIT_DIR', 'GIT_WORK_TREE', 'GIT_INDEX_FILE', 'GIT_COMMON_DIR', 'GIT_PREFIX', 'GIT_OBJECT_DIRECTORY',
            'GIT_ALTERNATE_OBJECT_DIRECTORIES', 'GIT_IMPLICIT_WORK_TREE', 'GIT_GRAFT_FILE', 'GIT_SHALLOW_FILE']

    final logger
    final boolean verbose
    final long timeoutSeconds
    final Map<String, String> environment

    ProcessRunner(logger, boolean verbose, long timeoutSeconds, Map<String, String> environment = [:]) {
        this.logger = logger
        this.verbose = verbose
        this.timeoutSeconds = timeoutSeconds
        this.environment = environment ?: [:]
    }

    Map shell(File directory, String command) {
        run(directory, shellCommand(command, isWindows()))
    }

    static List<String> shellCommand(String command, boolean windows) {
        // With /s, cmd.exe removes exactly the outer quotes. Without it, it can remove quotes of the command itself.
        windows ? ['cmd.exe', '/s', '/c', '"' + command + '"'] : ['/bin/sh', '-c', command]
    }

    Map run(File directory, List<String> arguments) {
        logger.lifecycle('[multi-repo] $ {}', CommandLineMask.mask(arguments))
        execute(directory, arguments, verbose, [:])
    }

    /**
     * Runs Git in exactly this repository. Without a limit, Git would use the repository around a directory
     * that is not one itself, such as a submodule that was not initialized.
     */
    Map git(File repository, List<String> command, boolean quiet = false) {
        if (!quiet) logger.lifecycle('[multi-repo] $ {}', CommandLineMask.mask(command))
        // The limit is a list of directories, so it has no effect if the path contains the separator.
        if (repository.path.contains(File.pathSeparator)) {
            Map check = execute(repository, [command.first(), '-C', repository.absolutePath, 'rev-parse', '--show-cdup'], false, [:])
            if (check.status == 'TIMED_OUT') return check
            if (check.stdout.trim()) {
                return [status: 'FAILED', message: "${repository} is not a git repository itself, but lies inside one"]
            }
        }
        execute(repository, command, verbose && !quiet, [GIT_CEILING_DIRECTORIES: repository.parent ?: ''])
    }

    private Map execute(File directory, List<String> arguments, boolean stream, Map<String, String> required) {
        // Callers may pass GStrings, which ProcessBuilder cannot copy into a String array.
        ProcessBuilder builder = new ProcessBuilder(arguments.collect { it.toString() }).directory(directory)
        builder.environment().keySet().removeAll(GIT_REPOSITORY_VARIABLES)
        builder.environment().putAll(environment)
        builder.environment().putAll(required)
        Process process = builder.start()
        OutputReader stdout = new OutputReader(process.inputStream, stream ? { logger.lifecycle(it) } : null)
        OutputReader stderr = new OutputReader(process.errorStream, stream ? { logger.warn(it) } : null)
        try {
            // There is no input to give: a command that reads it must see its end instead of waiting.
            process.outputStream.close()
            boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
            if (!finished) stop(process)
            // A background process can keep the output open for as long as it runs, so do not wait for the end.
            long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(OUTPUT_GRACE_MILLIS)
            boolean complete = [stdout, stderr].collect { it.finish(deadline) }.every()
            if (!finished) {
                return [status: 'TIMED_OUT', message: "Command timed out after ${timeoutSeconds}s: ${CommandLineMask.mask(arguments)}",
                        exitCode: null, stdout: stdout.text, stderr: stderr.text, timedOut: true]
            }
            if (!complete) {
                logger.warn('[multi-repo] The command left a process running in the background; its further output is not shown')
            }
            int exitCode = process.exitValue()
            return [status: exitCode == 0 ? 'SUCCESS' : 'FAILED',
                    message: "${arguments.first()} completed with exit code ${exitCode}",
                    exitCode: exitCode, stdout: stdout.text, stderr: stderr.text, timedOut: false]
        } catch (InterruptedException exception) {
            stop(process)
            throw exception
        }
    }

    /** Asks the process and its descendants to stop, then kills what is left after a grace period. */
    private static void stop(Process process) {
        // The process comes first, so that a shell does not go on with its next command when the current one ends.
        List<ProcessHandle> handles = [process.toHandle()] + process.descendants().toList()
        handles.each { it.destroy() }
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(STOP_GRACE_MILLIS)
        boolean interrupted = false
        try {
            while (handles.any { it.alive } && System.nanoTime() < deadline) Thread.sleep(20)
        } catch (InterruptedException ignored) {
            interrupted = true
        }
        handles.findAll { it.alive }.each { handle ->
            handle.descendants().toList().each { it.destroyForcibly() }
            handle.destroyForcibly()
        }
        if (interrupted) Thread.currentThread().interrupt()
    }

    /** Collects output on its own thread. After finish, it only drains the stream so that the writer is not blocked. */
    private static class OutputReader {
        private final StringBuilder captured = new StringBuilder()
        private final Thread thread
        private boolean finished
        private boolean truncated

        OutputReader(InputStream input, Closure emit) {
            thread = new Thread({
                try {
                    input.withReader { reader ->
                        String line
                        while ((line = reader.readLine()) != null) accept(line, emit)
                    }
                } catch (IOException ignored) {
                    // The stream was closed because the process was killed.
                }
            } as Runnable)
            thread.daemon = true
            thread.start()
        }

        private synchronized void accept(String line, Closure emit) {
            if (finished) return
            captured.append(line).append(System.lineSeparator())
            // Keep the end, where tools report what went wrong. Trimming only now and then avoids copying every line.
            if (captured.length() > 2 * MAX_CAPTURE_CHARS) trim()
            if (emit) emit.call(line)
        }

        /** Returns whether all output was read before the deadline. */
        boolean finish(long deadlineNanos) {
            long remaining = TimeUnit.NANOSECONDS.toMillis(deadlineNanos - System.nanoTime())
            thread.join(Math.max(1L, remaining))
            synchronized (this) { finished = true }
            !thread.alive
        }

        private void trim() {
            captured.delete(0, captured.length() - MAX_CAPTURE_CHARS)
            truncated = true
        }

        synchronized String getText() {
            if (captured.length() > MAX_CAPTURE_CHARS) trim()
            (truncated ? '[earlier output truncated]' + System.lineSeparator() : '') + captured
        }
    }

    private static boolean isWindows() { System.getProperty('os.name').toLowerCase().contains('win') }
}
