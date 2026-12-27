package dev.gradle.toolkit.multirepo.task

import dev.gradle.toolkit.multirepo.workspace.WorkspaceCommands
import org.gradle.api.GradleException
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

/** Runs a Git command that takes a branch in every repository. */
@DisableCachingByDefault(because = 'Runs external commands')
abstract class WorkspaceBranchTask extends WorkspaceTask {
    /** The Git command: switch, checkout, branch, pull or push. */
    @Internal abstract Property<String> getGitCommand()

    @Internal
    @Option(option = 'branch', description = 'The name of the branch. pullAll and pushAll use the current one if it is not given. {name} is the name of the repository.')
    abstract Property<String> getBranch()

    @TaskAction
    void run() {
        String command = gitCommand.get()
        boolean remote = command in ['pull', 'push']
        String name = branch.getOrNull()?.trim()
        if (!name && !remote) throw new GradleException("${this.name} needs a branch, for example: --branch=feature/x")
        if (name?.startsWith('-')) throw new GradleException("Not the name of a branch: $name. Use gitAll for the options of Git")
        new WorkspaceCommands(logger, workspace()).git([command] + (name ? (remote ? ['origin', name] : [name]) : []))
    }
}

/** Stages all changes in every repository. */
@DisableCachingByDefault(because = 'Runs external commands')
abstract class WorkspaceAddTask extends WorkspaceTask {
    @TaskAction
    void run() { new WorkspaceCommands(logger, workspace()).git(['add', '--all']) }
}

/** Commits what is staged in every repository. */
@DisableCachingByDefault(because = 'Runs external commands')
abstract class WorkspaceCommitTask extends WorkspaceTask {
    @Internal
    @Option(option = 'message', description = 'The commit message. {name} is the name of the repository.')
    abstract Property<String> getMessage()

    @TaskAction
    void run() {
        if (!message.getOrNull()?.trim()) throw new GradleException('commitAll needs a message, for example: --message="Describe the change"')
        new WorkspaceCommands(logger, workspace()).commit(message.get())
    }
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
