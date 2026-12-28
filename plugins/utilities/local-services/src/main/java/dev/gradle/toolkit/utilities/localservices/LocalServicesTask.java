package dev.gradle.toolkit.utilities.localservices;

import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Internal;
import org.gradle.work.DisableCachingByDefault;

import java.io.IOException;
import java.io.ObjectOutputStream;
import java.io.OutputStream;

/** Starts, stops or shows services. */
@DisableCachingByDefault(because = "Runs a program")
public abstract class LocalServicesTask extends ForegroundJavaTask {
    /** The services of the build script. Not set if the project has a program of its own. */
    @Internal
    abstract Property<DeclaredServices> getDeclared();

    /** Through the input and not as arguments: the environment can hold secrets, and all users can see arguments. */
    @Override
    protected void writeInput(OutputStream input) throws IOException {
        if (getDeclared().isPresent()) {
            ObjectOutputStream objects = new ObjectOutputStream(input);
            objects.writeObject(getDeclared().get());
            objects.flush();
        }
    }
}
