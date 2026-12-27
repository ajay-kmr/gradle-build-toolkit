package dev.gradle.toolkit.multirepo.workspace

import dev.gradle.toolkit.multirepo.process.ProcessRunner

/** Runs a program without a time limit and passes on each line of its output as it comes. */
class StepProcess {
    /** A program can leave one running in the background that keeps the output open. */
    private static final long OUTPUT_GRACE_MILLIS = 2000

    static final boolean WINDOWS = System.getProperty('os.name').toLowerCase().contains('win')

    /** Returns the exit code. */
    static int run(File directory, List<String> command, Map<String, String> environment, Closure line) {
        ProcessBuilder builder = new ProcessBuilder(command.collect { it.toString() }).directory(directory).redirectErrorStream(true)
        builder.environment().keySet().removeAll(ProcessRunner.GIT_REPOSITORY_VARIABLES)
        builder.environment().putAll(environment)
        Process process = builder.start()
        process.outputStream.close()
        boolean open = true
        Object lock = new Object()
        Thread reader = new Thread({
            try {
                process.inputStream.withReader { input ->
                    String text
                    while ((text = input.readLine()) != null) synchronized (lock) { if (open) line.call(text) }
                }
            } catch (IOException ignored) {
                // The program was stopped.
            }
        } as Runnable)
        reader.daemon = true
        reader.start()
        try {
            int code = process.waitFor()
            reader.join(OUTPUT_GRACE_MILLIS)
            code
        } catch (InterruptedException exception) {
            ProcessRunner.stop(process)
            throw exception
        } finally {
            synchronized (lock) { open = false }
        }
    }

    /** The output of a short command, or null if it fails. */
    static String capture(File directory, List<String> command) {
        List<String> lines = Collections.synchronizedList([])
        try {
            run(directory, command, [:]) { lines << it } == 0 ? lines.join('\n') : null
        } catch (IOException ignored) {
            null
        }
    }
}
