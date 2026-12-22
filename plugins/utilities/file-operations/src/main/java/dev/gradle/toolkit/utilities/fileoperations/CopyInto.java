package dev.gradle.toolkit.utilities.fileoperations;

import org.gradle.work.DisableCachingByDefault;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Copies files into a directory.
 */
@DisableCachingByDefault(because = "Copying is faster than loading from the cache")
public abstract class CopyInto extends FileTransformTask {
    @Override
    protected void transform(Path source, Path target) throws IOException {
        Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
    }
}
