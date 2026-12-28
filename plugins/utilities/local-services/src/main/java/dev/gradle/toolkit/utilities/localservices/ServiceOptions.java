package dev.gradle.toolkit.utilities.localservices;

import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.provider.Property;

import javax.inject.Inject;

/** One service in the build script. */
public abstract class ServiceOptions {
    private final String name;

    /** Creates the options of a service. */
    @Inject
    public ServiceOptions(String name) {
        this.name = name;
    }

    /** The name, from which those of the tasks are made. */
    public String getName() {
        return name;
    }

    /** What it is, for the descriptions of its tasks: "the web dashboard". */
    public abstract Property<String> getDescription();

    /** The executable and its arguments. No shell interprets them. */
    public abstract ListProperty<String> getCommand();

    /** The directory to run in. */
    public abstract DirectoryProperty getDirectory();

    /** Variables added to the environment. */
    public abstract MapProperty<String, String> getEnvironment();

    /** The port on which it listens. */
    public abstract Property<Integer> getPort();

    /** Whether the others start, and go on, without it. */
    public abstract Property<Boolean> getOptional();

    /** Whether startLocal uses one that already answers on the port. */
    public abstract Property<Boolean> getShared();

    /** Files that must exist before the start, relative to the directory, each with what to do if it is missing. */
    public abstract MapProperty<String, String> getRequiredFiles();
}
