package dev.gradle.toolkit.multirepo.task

import dev.gradle.toolkit.multirepo.workspace.WorkspaceBuild
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault

/** Cleans the repositories. */
@DisableCachingByDefault(because = 'Runs external commands')
abstract class WorkspaceCleanTask extends WorkspaceBuildTask {
    @Internal
    @Option(option = 'local-repository', description = 'Delete the local Maven repository of the workspace too.')
    abstract Property<Boolean> getLocalRepository()

    @Override
    protected void execute(WorkspaceBuild build) { build.clean(localRepository.getOrElse(false)) }
}
