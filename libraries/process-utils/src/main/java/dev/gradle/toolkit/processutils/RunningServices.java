package dev.gradle.toolkit.processutils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * How a second program stops what a start program runs. Ending a server from outside is not enough: the start program would start it again.
 *
 * <p>The start program writes a file NAME.pid for each of its parts. To stop one, the other program writes NAME.stop. The start program then
 * stops the part and deletes both files. A file of a program that was killed is recognized: no process has its number and start time.
 */
final class RunningServices implements AutoCloseable {
    private static final long POLL_MILLIS = 200;
    /** The start time of a process is calculated from the clock, which may have been set in between. */
    private static final Duration CLOCK = Duration.ofSeconds(5);

    private final Path folder;
    /** Without those that were stopped: another start program may run them by now, and requests are for that one. */
    private final List<String> mine;

    private RunningServices(Path folder, List<String> mine) {
        this.folder = folder;
        this.mine = new CopyOnWriteArrayList<>(mine);
    }

    /** Called by the start program, before it starts these parts. */
    static RunningServices register(Path folder, List<String> parts) throws IOException, LocalServiceException {
        for (String part : parts) {
            requireStopped(folder, part);
        }
        Files.createDirectories(folder);
        RunningServices registered = new RunningServices(folder, parts);
        ProcessHandle self = ProcessHandle.current();
        String text = self.pid() + " " + self.info().startInstant().map(Instant::toEpochMilli).orElse(0L);
        for (String part : parts) {
            Files.deleteIfExists(stopFile(folder, part));
            Files.writeString(pidFile(folder, part), text);
        }
        return registered;
    }

    static void requireStopped(Path folder, String part) throws LocalServiceException {
        if (isRunning(folder, part)) {
            throw new LocalServiceException("the " + part + " is running already; to stop it, run " + LocalServices.taskName("stop", part));
        }
    }

    /** Stops the parts that another program asks for, until this program ends. */
    void obey(ServiceRunner runner) {
        Thread thread = new Thread(() -> {
            try {
                while (true) {
                    List<String> asked = mine.stream().filter(part -> Files.exists(stopFile(folder, part))).toList();
                    if (!asked.isEmpty()) {
                        runner.stop(asked);
                        mine.removeAll(asked);
                        delete(asked);
                    }
                    Thread.sleep(POLL_MILLIS);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "stop requests");
        thread.setDaemon(true);
        thread.start();
    }

    /** Called when the parts have ended. */
    @Override
    public void close() {
        delete(mine);
    }

    private void delete(List<String> parts) {
        for (String part : parts) {
            try {
                Files.deleteIfExists(stopFile(folder, part));
                Files.deleteIfExists(pidFile(folder, part));
            } catch (IOException e) {
                System.err.println("note: cannot delete the files of the " + part + " in " + folder + ": " + e.getMessage());
            }
        }
    }

    /**
     * Asks for the end of these parts and waits for it.
     *
     * @return those that were running
     */
    static List<String> stop(Path folder, List<String> parts, Duration limit) throws IOException, InterruptedException, LocalServiceException {
        List<String> running = new ArrayList<>();
        for (String part : parts) {
            if (isRunning(folder, part)) {
                Files.writeString(stopFile(folder, part), "");
                running.add(part);
            }
        }
        long deadline = System.nanoTime() + limit.toNanos();
        for (String part : running) {
            while (isRunning(folder, part)) {
                if (System.nanoTime() > deadline) {
                    throw new LocalServiceException("the " + part + " has not stopped within " + limit.toSeconds() + " seconds");
                }
                Thread.sleep(POLL_MILLIS);
            }
        }
        return running;
    }

    /** Whether a start program runs this part. It may not answer yet. */
    static boolean isRunning(Path folder, String part) {
        return starter(folder, part).isPresent();
    }

    /** The start program that runs this part, if it still does. */
    private static Optional<ProcessHandle> starter(Path folder, String part) {
        try {
            String[] text = Files.readString(pidFile(folder, part)).strip().split(" ");
            long pid = Long.parseLong(text[0]);
            long started = Long.parseLong(text[1]);
            return ProcessHandle.of(pid).filter(ProcessHandle::isAlive)
                    .filter(process -> process.info().startInstant()
                            .map(start -> started == 0 || Math.abs(start.toEpochMilli() - started) < CLOCK.toMillis()).orElse(true));
        } catch (IOException | NumberFormatException | ArrayIndexOutOfBoundsException e) {
            return Optional.empty();
        }
    }

    private static Path pidFile(Path folder, String part) {
        return folder.resolve(part + ".pid");
    }

    private static Path stopFile(Path folder, String part) {
        return folder.resolve(part + ".stop");
    }
}
