package dev.gradle.toolkit.multirepo.task

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

import java.util.concurrent.TimeUnit

/**
 * Runs a Java program until it ends or the build is cancelled, and shows its output. When the build is cancelled, or
 * Gradle itself ends, the program sees the end of its standard input: it can then stop in its own time, which may be
 * longer than Gradle waits. JavaExec would kill it instead.
 */
@DisableCachingByDefault(because = 'Runs a program')
abstract class ForegroundJavaTask extends DefaultTask {
    /** Gradle ends a daemon 10 seconds after a build was cancelled. */
    private static final long STOP_SECONDS = 8

    @Classpath abstract ConfigurableFileCollection getClasspath()
    @Input abstract Property<String> getMainClass()
    @Input abstract ListProperty<String> getArguments()

    @TaskAction
    void run() {
        String java = new File(System.getProperty('java.home'), 'bin/java').path
        Process process = new ProcessBuilder([java, '-cp', classpath.asPath, mainClass.get()] + arguments.get()).redirectErrorStream(true).start()
        Thread reader = new Thread({
            try {
                process.inputStream.withReader { input ->
                    String line
                    while ((line = input.readLine()) != null) logger.lifecycle(line)
                }
            } catch (IOException ignored) {
                // The program has ended.
            }
        } as Runnable)
        reader.daemon = true
        reader.start()
        int code
        try {
            code = process.waitFor()
            reader.join(2000)
        } catch (InterruptedException exception) {
            process.outputStream.close()
            if (!process.waitFor(STOP_SECONDS, TimeUnit.SECONDS)) logger.warn('The program is still stopping. It ends by itself.')
            throw exception
        }
        if (code != 0) throw new GradleException("The program ended with exit code $code. See its output above.")
    }
}
