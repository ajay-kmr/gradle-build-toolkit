package dev.gradle.toolkit.multirepo.task

import dev.gradle.toolkit.multirepo.workspace.WorkspaceBuild
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault

/** Runs the service of the workspace until it is stopped. */
@DisableCachingByDefault(because = 'Runs external commands')
abstract class WorkspaceRunTask extends WorkspaceBuildTask {
    @Internal
    @Option(option = 'args', description = 'Arguments for the application, for example "--server.port=9090".')
    abstract Property<String> getArgs()

    @Override
    protected void execute(WorkspaceBuild build) { build.run(args.present ? ['--args=' + args.get()] : []) }
}
