package dev.gradle.toolkit.fileutils;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Path resolution that never leaves a root directory.
 */
public final class SafePaths {
    private SafePaths() {
    }

    /**
     * Resolves a relative path inside a root, following symbolic links that already exist.
     *
     * @throws UnsafePathException if the result is outside the root, or is the root itself
     */
    public static Path resolveInside(Path root, String relative) throws IOException {
        Path base = root.toAbsolutePath().normalize();
        Path target = base.resolve(relative).normalize();
        if (target.equals(base) || !target.startsWith(base)) {
            throw new UnsafePathException(relative, root);
        }
        if (base.toFile().exists()) {
            Path existing = target;
            while (!existing.toFile().exists()) {
                existing = existing.getParent();
            }
            if (!existing.toRealPath().startsWith(base.toRealPath())) {
                throw new UnsafePathException(relative, root);
            }
        }
        return target;
    }
}
