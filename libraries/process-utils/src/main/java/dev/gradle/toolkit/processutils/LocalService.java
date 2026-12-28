package dev.gradle.toolkit.processutils;

import java.io.IOException;
import java.util.Objects;

/** One of the {@link LocalServices}: its port, and how it is started. */
public final class LocalService {
    /** Checks what a service needs and says how to start it. Called only when it is about to start. */
    @FunctionalInterface
    public interface Preparation {
        /**
         * Returns the program.
         *
         * @throws LocalServiceException if something is missing
         */
        ServiceSpec prepare() throws LocalServiceException, IOException;
    }

    final String name;
    final Preparation preparation;
    int port;
    String portAdvice = "";
    String unavailable = "";
    boolean optional;
    boolean shared;

    /**
     * Creates a service.
     *
     * @param name        letters, digits, "-" and "_"; {@code all}, {@code stop} and {@code status} are taken. The
     *                    prepared {@link ServiceSpec} has the same name
     * @param preparation what to do before the start
     */
    public LocalService(String name, Preparation preparation) {
        // It becomes the name of a file, a task and an argument
        if (!name.matches("[A-Za-z][A-Za-z0-9_-]*") || name.matches("all|stop|status|local")) {
            throw new IllegalArgumentException("Not a name for a service: '" + name + "'");
        }
        this.name = name;
        this.preparation = Objects.requireNonNull(preparation);
    }

    /** Sets the port on which it listens on this machine. Without one its state is only known if it was started here. */
    public LocalService port(int number) {
        if (number < 1 || number > 65535) {
            throw new IllegalArgumentException("Not a port for '" + name + "': " + number);
        }
        port = number;
        return this;
    }

    /** Sets what to do when another program has the port: a sentence that is added to the message. */
    public LocalService portAdvice(String advice) {
        portAdvice = advice;
        return this;
    }

    /** Lets the others start without it when its preparation fails. */
    public LocalService optional() {
        optional = true;
        return this;
    }

    /** Uses one that already answers on the port when all are started, and leaves that one running when all are stopped. */
    public LocalService shared() {
        shared = true;
        return this;
    }

    /** Says why it cannot run on this machine, for example because another one is configured. The others start without it. */
    public LocalService unavailable(String reason) {
        unavailable = reason;
        return this;
    }
}
