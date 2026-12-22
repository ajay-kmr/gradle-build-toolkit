package dev.gradle.toolkit.utilities.fileoperations;

import dev.gradle.toolkit.fileutils.TextFiles;
import dev.gradle.toolkit.fileutils.Tokens;
import org.gradle.api.GradleException;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.work.DisableCachingByDefault;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Copies UTF-8 text files and replaces tokens such as {@literal @name@}.
 */
@DisableCachingByDefault(because = "Copying is faster than loading from the cache")
public abstract class ReplaceTokens extends FileTransformTask {
    /**
     * Values by token name.
     */
    @Input
    public abstract MapProperty<String, String> getTokens();

    /**
     * The text before a token name.
     */
    @Input
    public abstract Property<String> getBeginToken();

    /**
     * The text after a token name.
     */
    @Input
    public abstract Property<String> getEndToken();

    @Override
    protected void transform(Path source, Path target) throws IOException {
        try {
            TextFiles.write(target, Tokens.replace(Files.readString(source), getTokens().get(),
                    getBeginToken().get(), getEndToken().get()));
        } catch (IllegalArgumentException e) {
            throw new GradleException(source + ": " + e.getMessage() + ". Add them to 'tokens'.", e);
        }
    }
}
