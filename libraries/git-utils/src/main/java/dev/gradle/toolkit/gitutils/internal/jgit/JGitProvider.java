package dev.gradle.toolkit.gitutils.internal.jgit;

import dev.gradle.toolkit.gitutils.GitException;
import dev.gradle.toolkit.gitutils.GitProvider;
import dev.gradle.toolkit.gitutils.GitRepository;
import dev.gradle.toolkit.gitutils.NotARepositoryException;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Opens repositories with JGit.
 */
public final class JGitProvider implements GitProvider {
    @Override
    public GitRepository openRepository(Path path) throws GitException {
        FileRepositoryBuilder builder = new FileRepositoryBuilder().findGitDir(path.toAbsolutePath().normalize().toFile());
        if (builder.getGitDir() == null) {
            throw new NotARepositoryException(path);
        }
        Repository repository = null;
        try {
            repository = builder.setMustExist(true).build();
            repository.resolve("HEAD");
            return new JGitRepository(repository);
        } catch (IOException | RuntimeException e) {
            if (repository != null) {
                repository.close();
            }
            throw new GitException("Cannot read the Git repository at " + builder.getGitDir() + ": " + e.getMessage(), e);
        }
    }
}
