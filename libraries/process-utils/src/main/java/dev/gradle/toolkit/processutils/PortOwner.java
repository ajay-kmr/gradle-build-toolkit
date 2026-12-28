package dev.gradle.toolkit.processutils;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Finds the process that listens on a port of this machine. Java has nothing for this, so each system is asked in its own way. */
final class PortOwner {
    private static final Path PROC = Path.of("/proc");
    private static final Pattern WINDOWS_LINE = Pattern.compile("\\s*TCP\\s+\\S+:([0-9]+)\\s+\\S+:0\\s+\\S+\\s+([0-9]+)\\s*");

    private PortOwner() {
    }

    /** Empty if there is none, or if it belongs to another user, such as that of a container. */
    static Optional<ProcessHandle> find(int port) {
        try {
            Optional<Long> pid;
            if (LocalServices.WINDOWS) {
                pid = windows(output("netstat", "-ano"), port);
            } else if (Files.isReadable(PROC.resolve("net/tcp"))) {
                pid = linux(port);
            } else {
                pid = output("lsof", "-nP", "-iTCP:" + port, "-sTCP:LISTEN", "-t").stream().findFirst().map(line -> Long.parseLong(line.strip()));
            }
            return pid.flatMap(ProcessHandle::of);
        } catch (IOException | NumberFormatException e) {
            return Optional.empty();
        }
    }

    /** The memory that a process uses, in bytes. Only Linux tells it without another program. */
    static Optional<Long> memory(long pid) {
        try {
            return Files.readAllLines(PROC.resolve(pid + "/status")).stream().filter(line -> line.startsWith("VmRSS:"))
                    .map(line -> Long.parseLong(line.replaceAll("[^0-9]", "")) * 1024).findFirst();
        } catch (IOException | NumberFormatException e) {
            return Optional.empty();
        }
    }

    /** A line of netstat that has the remote port 0 is one that listens. The word for it depends on the language of Windows. */
    static Optional<Long> windows(List<String> lines, int port) {
        return lines.stream().map(WINDOWS_LINE::matcher).filter(Matcher::matches).filter(line -> Integer.parseInt(line.group(1)) == port)
                .map(line -> Long.parseLong(line.group(2))).findFirst();
    }

    private static Optional<Long> linux(int port) throws IOException {
        Set<String> sockets = new HashSet<>();
        String local = String.format(Locale.ROOT, ":%04X", port);
        for (String table : List.of("net/tcp", "net/tcp6")) {
            if (Files.isReadable(PROC.resolve(table))) {
                for (String line : Files.readAllLines(PROC.resolve(table))) {
                    // number, local address, remote address, state (0A: listens), ..., the socket as the tenth
                    String[] fields = line.strip().split("\\s+");
                    if (fields.length > 9 && fields[1].endsWith(local) && "0A".equals(fields[3])) {
                        sockets.add("socket:[" + fields[9] + "]");
                    }
                }
            }
        }
        return sockets.isEmpty() ? Optional.empty()
                : ProcessHandle.allProcesses().map(ProcessHandle::pid).filter(pid -> hasOpen(pid, sockets)).findFirst();
    }

    private static boolean hasOpen(long pid, Set<String> sockets) {
        try (DirectoryStream<Path> files = Files.newDirectoryStream(PROC.resolve(pid + "/fd"))) {
            for (Path file : files) {
                try {
                    if (sockets.contains(Files.readSymbolicLink(file).toString())) {
                        return true;
                    }
                } catch (IOException e) {
                    // Closed in between
                }
            }
        } catch (IOException | java.nio.file.DirectoryIteratorException e) {
            // Of another user, or it has ended
        }
        return false;
    }

    private static List<String> output(String... command) throws IOException {
        Process process = new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        process.getOutputStream().close();
        return new String(process.getInputStream().readAllBytes(), Charset.defaultCharset()).lines().toList();
    }
}
