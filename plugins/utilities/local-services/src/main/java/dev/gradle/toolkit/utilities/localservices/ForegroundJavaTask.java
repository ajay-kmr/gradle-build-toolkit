package dev.gradle.toolkit.utilities.localservices;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Classpath;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Runs a Java program until it ends or the build is cancelled, and shows its output. When the build is cancelled, or
 * Gradle itself ends, the program sees the end of its standard input: it can then stop in its own time, which may be
 * longer than Gradle waits. JavaExec would kill it instead.
 */
@DisableCachingByDefault(because = "Runs a program")
public abstract class ForegroundJavaTask extends DefaultTask {
    /** Gradle ends a daemon 10 seconds after a build was cancelled. */
    private static final long STOP_SECONDS = 8;

    /** The classpath of the program. */
    @Classpath
    public abstract ConfigurableFileCollection getClasspath();

    /** The class with the main method. */
    @Input
    public abstract Property<String> getMainClass();

    /** The arguments of the program. */
    @Input
    public abstract ListProperty<String> getArguments();

    /** Writes what the program reads first. The input stays open until the program has to stop. */
    protected void writeInput(OutputStream input) throws IOException {
        // Nothing by default
    }

    /** Runs the program. */
    @TaskAction
    public void run() throws IOException, InterruptedException {
        List<String> command = new ArrayList<>(List.of(new File(System.getProperty("java.home"), "bin/java").getPath(),
                "-cp", getClasspath().getAsPath(), getMainClass().get()));
        command.addAll(getArguments().get());
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        Thread reader = new Thread(() -> show(process), "output of " + getName());
        reader.setDaemon(true);
        reader.start();
        int code;
        try {
            writeInput(process.getOutputStream());
            code = process.waitFor();
            reader.join(2000);
        } catch (InterruptedException e) {
            process.getOutputStream().close();
            if (!process.waitFor(STOP_SECONDS, TimeUnit.SECONDS)) {
                getLogger().warn("The program is still stopping. It ends by itself.");
            }
            throw e;
        }
        if (code != 0) {
            throw new GradleException("The program ended with exit code " + code + ". See its output above.");
        }
    }

    private void show(Process process) {
        try (BufferedReader output = new BufferedReader(new InputStreamReader(process.getInputStream(), Charset.defaultCharset()))) {
            for (String line = output.readLine(); line != null; line = output.readLine()) {
                getLogger().lifecycle(line);
            }
        } catch (IOException e) {
            // The program has ended
        }
    }
}
