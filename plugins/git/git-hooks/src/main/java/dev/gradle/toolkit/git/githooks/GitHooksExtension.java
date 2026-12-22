package dev.gradle.toolkit.git.githooks;

import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.provider.Property;

/**
 * Configures Git hooks.
 */
public abstract class GitHooksExtension {
    /**
     * A directory inside the repository.
     */
    public abstract DirectoryProperty getRepositoryDirectory();

    /**
     * Shell commands by hook name, such as {@code pre-commit}.
     */
    public abstract MapProperty<String, String> getHooks();

    /**
     * Whether to replace hooks that this plugin did not write.
     */
    public abstract Property<Boolean> getOverwriteExisting();
}
