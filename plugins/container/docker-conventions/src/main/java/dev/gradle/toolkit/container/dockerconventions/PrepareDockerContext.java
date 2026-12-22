package dev.gradle.toolkit.container.dockerconventions;

import dev.gradle.toolkit.fileutils.TextFiles;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Writes a Dockerfile that runs a JAR as a non-root user.
 */
@DisableCachingByDefault(because = "Copying is faster than loading from the cache")
public abstract class PrepareDockerContext extends DefaultTask {
    /**
     * The executable JAR.
     */
    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    public abstract RegularFileProperty getJar();

    /**
     * The base image.
     */
    @Input
    public abstract Property<String> getBaseImage();

    /**
     * The context directory to write.
     */
    @OutputDirectory
    public abstract DirectoryProperty getOutputDirectory();

    /**
     * Writes the context.
     */
    @TaskAction
    public void prepare() throws IOException {
        Path directory = getOutputDirectory().get().getAsFile().toPath();
        Files.copy(getJar().get().getAsFile().toPath(), directory.resolve("app.jar"), StandardCopyOption.REPLACE_EXISTING);
        TextFiles.write(directory.resolve("Dockerfile"), """
                FROM %s
                WORKDIR /app
                COPY app.jar app.jar
                USER 10001:10001
                ENTRYPOINT ["java", "-jar", "/app/app.jar"]
                """.formatted(getBaseImage().get()));
    }
}
