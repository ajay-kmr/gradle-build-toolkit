package dev.gradle.toolkit.multirepo.task

import dev.gradle.toolkit.multirepo.workspace.WorkspaceCommands
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault

/** Goes through the repositories one after another. */
@DisableCachingByDefault(because = 'Runs external commands')
abstract class WorkspaceStatusTask extends WorkspaceTask {
    @TaskAction
    void run() { new WorkspaceCommands(logger, workspace()).status() }
}

/** Runs one Git command in every repository. */
@DisableCachingByDefault(because = 'Runs external commands')
abstract class WorkspaceGitTask extends WorkspaceTask {
    @Internal
    @Option(option = 'args', description = 'The Git command, for example "switch -c feature/x". {name} is the name of the repository.')
    abstract Property<String> getArgs()

    @TaskAction
    void run() { new WorkspaceCommands(logger, workspace()).git(words(args)) }
}

/** Runs one line of shell in every repository. */
@DisableCachingByDefault(because = 'Runs external commands')
abstract class WorkspaceExecTask extends WorkspaceTask {
    @Internal
    @Option(option = 'command', description = 'The command. {name} and the variable WORKSPACE_NAME are the name of the repository.')
    abstract Property<String> getCommand()

    @TaskAction
    void run() { new WorkspaceCommands(logger, workspace()).shell(command.getOrNull()) }
}

/** Clones the repositories that are not there yet. */
@DisableCachingByDefault(because = 'Runs external commands')
abstract class WorkspaceCloneTask extends WorkspaceTask {
    @Internal
    @Option(option = 'url', description = 'Where the repositories are, without the name: git@github.com:<owner>. Default: WORKSPACE_GIT_URL, or beside the origin of this project.')
    abstract Property<String> getUrl()

    @Internal
    @Option(option = 'args', description = 'Options for git clone, for example "--depth 1".')
    abstract Property<String> getArgs()

    @Override
    protected Map<String, String> options() { super.options() + [WORKSPACE_GIT_URL: url.getOrNull()] }

    @TaskAction
    void run() { new WorkspaceCommands(logger, workspace()).cloneMissing(words(args)) }
}
