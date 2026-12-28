package dev.gradle.toolkit.processutils;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Starts, stops and shows the services of a project on this machine, together or one by one. A start stays in the
 * foreground. Another process with the same run directory can stop what it started.
 */
public final class LocalServices {
    static final boolean WINDOWS = System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win");
    /** The argument for a program whose input is closed when it has to stop, as the tasks of the plugin local-services do. */
    public static final String STOP_WITH_INPUT = "--stop-with-input";
    private static final String ALL = "all";
    private static final Duration NEVER = Duration.ofDays(36500);
    private static final DateTimeFormatter STARTED = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final List<LocalService> services;
    private final Path runDirectory;
    private final Consumer<String> messages;
    private Duration restartAfter = Duration.ofMinutes(1);
    private Duration stopTimeout = Duration.ofMinutes(1);
    private String startMessage = "";
    private String windowsAdvice = "";

    /**
     * Creates the services.
     *
     * @param services     in the order in which they start
     * @param runDirectory where the running ones are noted; the same for each process that starts or stops them
     * @param messages     receives what happens, line by line
     */
    public LocalServices(List<LocalService> services, Path runDirectory, Consumer<String> messages) {
        this.services = List.copyOf(services);
        this.runDirectory = runDirectory;
        this.messages = messages;
        if (services.stream().map(service -> service.name).distinct().count() != services.size()) {
            throw new IllegalArgumentException("Two services have the same name");
        }
    }

    /** Sets how long a service must have run to be started again when it ends. Only when all are started; default: a minute. */
    public LocalServices restartAfter(Duration duration) {
        restartAfter = duration;
        return this;
    }

    /** Sets how long a service may take to stop before it is killed; default: a minute. */
    public LocalServices stopTimeout(Duration duration) {
        stopTimeout = duration;
        return this;
    }

    /** Sets what to say when all are started, such as the address to open. */
    public LocalServices startMessage(String text) {
        startMessage = text;
        return this;
    }

    /** Sets how to stop the services gently on Windows, if there is a way: a sentence that is added to the warning there. */
    public LocalServices windowsAdvice(String text) {
        windowsAdvice = text;
        return this;
    }

    /** The name of a Gradle task for a service: {@code start} and {@code my-app} make {@code startMyApp}. */
    public static String taskName(String verb, String service) {
        StringBuilder name = new StringBuilder(verb);
        for (String word : service.split("[-_]+")) {
            name.append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
        }
        return name.toString();
    }

    /**
     * Does what the arguments of a program say, then ends this process: nothing or {@code all} starts all services, a
     * name starts that one, {@code stop} before them stops, and {@code status} shows what runs.
     *
     * @param program   the name of the program, for the usage
     * @param arguments its arguments
     */
    public void launch(String program, String... arguments) throws InterruptedException {
        int code;
        try {
            List<String> given = new ArrayList<>(List.of(arguments));
            boolean stopWithInput = given.remove(STOP_WITH_INPUT);
            boolean stop = !given.isEmpty() && "stop".equals(given.get(0));
            if (stop) {
                given.remove(0);
            }
            String what = given.isEmpty() ? ALL : given.get(0);
            boolean status = !stop && "status".equals(what);
            if (given.size() > 1 || !status && !ALL.equals(what) && services.stream().noneMatch(service -> service.name.equals(what))) {
                throw new LocalServiceException("usage: " + program + " [stop] [" + String.join("|", services.stream().map(s -> s.name).toList())
                        + "], or " + program + " status");
            }
            if (status) {
                status();
                code = 0;
            } else if (stop) {
                stop(what);
                code = 0;
            } else {
                code = start(what, stopWithInput);
            }
        } catch (LocalServiceException | IOException e) {
            System.err.println("ERROR: " + e.getMessage());
            code = 1;
        }
        System.exit(code);
    }

    private int start(String what, boolean stopWithInput) throws LocalServiceException, IOException, InterruptedException {
        ServiceRunner runner = prepare(what);
        RunningServices running = RunningServices.register(runDirectory, runner.names());
        // Ctrl+C reaches the services too. On Windows nothing else asks them to stop, so there they get the time to do it by themselves
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            runner.stop(WINDOWS && !stopWithInput ? stopTimeout : Duration.ZERO);
            running.close();
        }, "stop"));
        running.obey(runner);
        if (stopWithInput) {
            Thread input = new Thread(() -> awaitEndOfInput(runner), "input");
            input.setDaemon(true);
            input.start();
            if (WINDOWS) {
                note("on Windows, Ctrl+C in Gradle ends the services at once, before they can save their state. " + windowsAdvice);
            }
        }
        return runner.run();
    }

    private static void awaitEndOfInput(ServiceRunner runner) {
        try {
            while (System.in.read() >= 0) {
                // Only its end matters
            }
        } catch (IOException e) {
            // The same as its end
        }
        runner.stop(Duration.ZERO);
    }

    /**
     * Checks what is needed and returns the programs, not started yet.
     *
     * @param what the name of a service, or {@code all}
     */
    public ServiceRunner prepare(String what) throws LocalServiceException, IOException {
        boolean all = ALL.equals(what);
        List<ServiceSpec> programs = new ArrayList<>();
        for (LocalService service : named(what)) {
            if (!service.unavailable.isEmpty()) {
                if (all) {
                    continue;
                }
                throw new LocalServiceException(service.unavailable);
            }
            RunningServices.requireStopped(runDirectory, service.name);
            if (service.port != 0 && portInUse(service.port)) {
                if (all && service.shared) {
                    messages.accept("The " + service.name + " that already runs on port " + service.port + " is used.");
                    continue;
                }
                throw new LocalServiceException("port " + service.port + " is already in use: is the " + service.name + " running already? "
                        + service.portAdvice);
            }
            try {
                programs.add(service.preparation.prepare());
            } catch (LocalServiceException e) {
                if (!all || !service.optional) {
                    throw e;
                }
                note(e.getMessage() + ". The rest starts without the " + service.name);
            }
        }
        if (programs.isEmpty()) {
            throw new LocalServiceException("there is nothing to start");
        }
        if (all && !startMessage.isEmpty()) {
            messages.accept(startMessage);
        }
        // One that is started alone is not started again
        return new ServiceRunner(programs, all ? restartAfter : NEVER, stopTimeout, messages);
    }

    /**
     * Stops what another process started, and waits for its end.
     *
     * @param what the name of a service, or {@code all}
     * @throws LocalServiceException if one runs that was not started with this run directory
     */
    public void stop(String what) throws LocalServiceException, IOException, InterruptedException {
        boolean all = ALL.equals(what);
        List<LocalService> wanted = named(what);
        // The start program kills a service that takes longer than its own limit
        List<String> stopped = RunningServices.stop(runDirectory, wanted.stream().map(service -> service.name).toList(), stopTimeout.plusSeconds(15));
        List<String> others = new ArrayList<>();
        for (LocalService service : wanted) {
            if (stopped.contains(service.name)) {
                messages.accept("The " + service.name + " has stopped.");
            } else if (!answers(service)) {
                // Nothing to do, and with "all" nothing to say: often only some of the services run
                if (!all) {
                    messages.accept("The " + service.name + " is already stopped.");
                }
            } else if (all && service.shared) {
                // It may have been used by the others, but it was not started with them
                note("the " + service.name + " on port " + service.port + " was not started by these commands, so it goes on");
            } else {
                others.add("the " + service.name + " on port " + service.port);
            }
        }
        if (!others.isEmpty()) {
            throw new LocalServiceException("not stopped, because it was started in another way: " + String.join(", ", others)
                    + ". Press Ctrl+C in its window, or stop its container");
        }
        if (all && stopped.isEmpty()) {
            messages.accept("Everything is already stopped.");
        }
    }

    /** Shows for each service whether it runs, and the process that does. */
    public void status() {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[] {"SERVICE", "STATUS", "PID", "PORT", "STARTED", "UPTIME", "MEMORY", "ADDRESS", "NOTE"});
        for (LocalService service : services) {
            boolean answers = answers(service);
            boolean ours = RunningServices.isRunning(runDirectory, service.name);
            boolean runs = answers || ours && service.port == 0;
            String note = service.unavailable;
            if (answers && !ours) {
                note = "not started by these commands, so they cannot stop it";
            } else if (!runs && ours) {
                note = "does not answer yet; if this stays, see the output of the start command";
            }
            Optional<ProcessHandle> process = answers ? PortOwner.find(service.port) : Optional.empty();
            Optional<Instant> started = process.flatMap(p -> p.info().startInstant());
            rows.add(new String[] {service.name, runs ? "RUNNING" : ours ? "STARTING" : "STOPPED",
                    process.map(p -> String.valueOf(p.pid())).orElse("-"),
                    service.port == 0 ? "-" : String.valueOf(service.port),
                    started.map(time -> STARTED.format(time.atZone(ZoneId.systemDefault()))).orElse("-"),
                    started.map(time -> uptime(Duration.between(time, Instant.now()))).orElse("-"),
                    process.flatMap(p -> PortOwner.memory(p.pid())).map(bytes -> bytes / (1024 * 1024) + " MB").orElse("-"),
                    answers ? "http://localhost:" + service.port : "-", note});
        }
        int[] widths = new int[rows.get(0).length];
        rows.forEach(row -> Arrays.setAll(widths, column -> Math.max(widths[column], row[column].length())));
        for (String[] row : rows) {
            StringBuilder line = new StringBuilder();
            for (int column = 0; column < row.length; column++) {
                line.append(row[column]).append(" ".repeat(widths[column] - row[column].length() + 2));
            }
            messages.accept(line.toString().stripTrailing());
        }
    }

    /** The two largest units: 2d 3h, 3h 5m, 5m 12s. */
    static String uptime(Duration time) {
        if (time.toDays() > 0) {
            return time.toDays() + "d " + time.toHoursPart() + "h";
        }
        return time.toHours() > 0 ? time.toHours() + "h " + time.toMinutesPart() + "m" : time.toMinutes() + "m " + time.toSecondsPart() + "s";
    }

    private List<LocalService> named(String what) throws LocalServiceException {
        List<LocalService> found = ALL.equals(what) ? services : services.stream().filter(service -> service.name.equals(what)).toList();
        if (found.isEmpty()) {
            throw new LocalServiceException("no service '" + what + "'");
        }
        return found;
    }

    private void note(String text) {
        messages.accept(("note: " + text).stripTrailing());
    }

    private static boolean answers(LocalService service) {
        return service.port != 0 && portInUse(service.port);
    }

    /** Whether a program listens on a port of this machine. */
    public static boolean portInUse(int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 2000);
            return true;
        } catch (IOException | IllegalArgumentException e) {
            return false;
        }
    }
}
