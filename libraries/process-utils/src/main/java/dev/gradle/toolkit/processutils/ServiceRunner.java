package dev.gradle.toolkit.processutils;

import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Runs several long-running programs together. One that has run for a while is started again when it ends. One that ends
 * earlier would only end again: if it is required everything stops, else the others go on without it. The programs share
 * the output of this process.
 */
public final class ServiceRunner {
    /** An interrupt from the keyboard may end a program before this process gets it. */
    private static final long SETTLE_MILLIS = 2000;

    private final List<ServiceSpec> services;
    private final Duration restartAfter;
    private final Duration stopTimeout;
    private final Consumer<String> messages;
    private final Map<ServiceSpec, Running> running = new LinkedHashMap<>();
    private final BlockingQueue<ServiceSpec> ended = new LinkedBlockingQueue<>();
    /** The names of those that were stopped one by one. */
    private final Set<String> stopped = new HashSet<>();
    private boolean stopping;

    private record Running(Process process, long startedNanos) {
    }

    /**
     * Creates a runner.
     *
     * @param services     the programs, in the order in which they start
     * @param restartAfter how long a program must have run to be started again
     * @param stopTimeout  how long a program may take to stop before it is killed
     * @param messages     receives what happens to the programs
     */
    public ServiceRunner(List<ServiceSpec> services, Duration restartAfter, Duration stopTimeout, Consumer<String> messages) {
        this.services = List.copyOf(services);
        this.restartAfter = restartAfter;
        this.stopTimeout = stopTimeout;
        this.messages = messages;
    }

    /** The names of the programs, in the order in which they start. */
    public List<String> names() {
        return services.stream().map(ServiceSpec::name).toList();
    }

    /**
     * Starts the programs and waits until all have ended, a required one has failed or {@link #stop} was called.
     *
     * @return the exit code of the program that ended last, 0 if it was stopped by its name
     */
    public int run() throws IOException, InterruptedException {
        try {
            for (ServiceSpec service : services) {
                launch(service);
            }
            int code = 0;
            while (hasRunning()) {
                ServiceSpec service = ended.take();
                Running last = remove(service);
                if (last == null) {
                    continue;
                }
                code = last.process().exitValue();
                boolean lasted = System.nanoTime() - last.startedNanos() >= restartAfter.toNanos();
                if (!isStopped(service)) {
                    Thread.sleep(SETTLE_MILLIS);
                }
                if (isStopping()) {
                    break;
                }
                if (isStopped(service)) {
                    code = 0;
                    messages.accept("The " + service.name() + " was stopped.");
                    continue;
                }
                if (lasted) {
                    messages.accept("The " + service.name() + " has ended (code " + code + "). It is started again.");
                    launch(service);
                } else if (service.required()) {
                    break;
                } else {
                    messages.accept("The " + service.name() + " has ended right after its start, see above. The rest goes on without it.");
                }
            }
            return code;
        } finally {
            stop(Duration.ZERO);
        }
    }

    /**
     * Stops every program and starts none again. Returns when all have ended.
     *
     * @param patience how long to wait first for programs that got the same interrupt from the keyboard. Windows has no
     *                 way to ask a program to stop, so there it would be killed at once without this
     */
    public void stop(Duration patience) {
        List<Process> processes = new ArrayList<>();
        synchronized (this) {
            stopping = true;
            running.values().forEach(r -> processes.add(r.process()));
        }
        end(processes, patience);
    }

    /**
     * Stops only the programs with these names and does not start them again. The others go on. Returns when they have
     * ended. {@link #run} returns when no program is left.
     *
     * @param names the names of the programs; one that is not running is only not started again
     */
    public void stop(Collection<String> names) {
        List<Process> processes = new ArrayList<>();
        synchronized (this) {
            stopped.addAll(names);
            running.forEach((service, r) -> {
                if (names.contains(service.name())) {
                    processes.add(r.process());
                }
            });
        }
        end(processes, Duration.ZERO);
    }

    private void end(List<Process> processes, Duration patience) {
        boolean interrupted = Thread.interrupted();
        interrupted |= await(processes, patience);
        // A program such as a launcher may not pass the request on, so its children are asked too.
        List<ProcessHandle> handles = new ArrayList<>();
        for (Process process : processes) {
            if (process.isAlive()) {
                handles.add(process.toHandle());
                process.descendants().forEach(handles::add);
            }
        }
        handles.forEach(ProcessHandle::destroy);
        interrupted |= await(processes, stopTimeout);
        handles.stream().filter(ProcessHandle::isAlive).forEach(ProcessHandle::destroyForcibly);
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    private static boolean await(List<Process> processes, Duration limit) {
        long deadline = System.nanoTime() + limit.toNanos();
        boolean interrupted = false;
        for (Process process : processes) {
            while (process.isAlive() && System.nanoTime() < deadline) {
                try {
                    process.waitFor(Math.max(1, deadline - System.nanoTime()), TimeUnit.NANOSECONDS);
                } catch (InterruptedException e) {
                    interrupted = true;
                }
            }
        }
        return interrupted;
    }

    private synchronized void launch(ServiceSpec service) throws IOException {
        if (stopping || stopped.contains(service.name())) {
            return;
        }
        ProcessBuilder builder = new ProcessBuilder(service.command()).directory(service.directory().toFile()).inheritIO()
                .redirectInput(new File(File.separatorChar == '\\' ? "NUL" : "/dev/null"));
        builder.environment().putAll(service.environment());
        Process process = builder.start();
        running.put(service, new Running(process, System.nanoTime()));
        process.onExit().thenRun(() -> ended.add(service));
    }

    private synchronized Running remove(ServiceSpec service) {
        return running.remove(service);
    }

    private synchronized boolean hasRunning() {
        return !running.isEmpty();
    }

    private synchronized boolean isStopped(ServiceSpec service) {
        return stopped.contains(service.name());
    }

    private synchronized boolean isStopping() {
        return stopping;
    }
}
