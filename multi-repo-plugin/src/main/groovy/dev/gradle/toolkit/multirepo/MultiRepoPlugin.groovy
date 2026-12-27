package dev.gradle.toolkit.multirepo

import dev.gradle.toolkit.multirepo.task.MultiRepoExecutionTask
import dev.gradle.toolkit.multirepo.task.RepositoryLock
import dev.gradle.toolkit.multirepo.task.WorkspaceBuildTask
import dev.gradle.toolkit.multirepo.task.WorkspaceCleanTask
import dev.gradle.toolkit.multirepo.task.WorkspaceCloneTask
import dev.gradle.toolkit.multirepo.task.WorkspaceExecTask
import dev.gradle.toolkit.multirepo.task.WorkspaceGitTask
import dev.gradle.toolkit.multirepo.task.WorkspaceRunTask
import dev.gradle.toolkit.multirepo.task.WorkspaceStatusTask
import dev.gradle.toolkit.multirepo.task.WorkspaceTask
import dev.gradle.toolkit.multirepo.workspace.WorkspaceSpec
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.logging.LogLevel
import org.gradle.api.logging.configuration.ShowStacktrace

class MultiRepoPlugin implements Plugin<Project> {
    @Override
    void apply(Project project) {
        def extension = project.extensions.create('multiRepo', MultiRepoExtension, project)
        def repositoryLock = project.gradle.sharedServices.registerIfAbsent('multiRepoRepositoryLock', RepositoryLock) {
            it.maxParallelUsages.set(1)
        }
        project.tasks.withType(MultiRepoExecutionTask).configureEach { it.usesService(repositoryLock) }

        project.tasks.withType(WorkspaceTask).configureEach { it.usesService(repositoryLock) }

        registerTask(project, extension, 'multiRepoGradle', 'Executes configured Gradle tasks in each repository.', 'gradle')
        registerTask(project, extension, 'multiRepoCommand', 'Executes configured shell commands in each repository.', 'command')
        registerTask(project, extension, 'multiRepoGit', 'Executes configured structured Git operations in each repository.', 'git')
        registerTask(project, extension, 'multiRepoGitCommand', 'Executes configured raw Git commands in each repository.', 'gitCommand')
        registerTask(project, extension, 'multiRepoRun', 'Executes all configured operations in each repository.', 'all')
        // Registered as soon as a plan is declared, so that the build script can configure the task by name.
        extension.plans.whenDeclared { PlanSpec plan -> registerPlanTask(project, extension, plan) }
        extension.whenWorkspaceDeclared { WorkspaceSpec workspace -> registerWorkspaceTasks(project, workspace) }

        project.afterEvaluate { extension.validate() }
    }

    private static void registerTask(Project project, MultiRepoExtension extension, String name, String description, String mode) {
        project.tasks.register(name, MultiRepoExecutionTask) { task ->
            task.description = description
            task.executionMode.set(mode)
            useDefaults(project, task, extension, { extension.repositories.items },
                    { extension.operationGroups().findAll { mode == 'all' || it.type == mode } },
                    { extension.execution.failurePolicy })
        }
    }

    private static void registerPlanTask(Project project, MultiRepoExtension extension, PlanSpec plan) {
        project.tasks.register(plan.taskName, MultiRepoExecutionTask) { task ->
            task.description = "Executes plan '${plan.name}' across its configured repositories."
            task.executionMode.set('plan')
            task.nothingSelected.convention(project.provider { plan.repositories != null && plan.repositories.isEmpty() })
            useDefaults(project, task, extension,
                    { selectedRepositories(extension, plan) },
                    { plan.operations }, { plan.failurePolicy ?: extension.execution.failurePolicy })
        }
    }

    /** The repositories of a plan, in the order in which the plan lists them. */
    private static List<RepositorySpec> selectedRepositories(MultiRepoExtension extension, PlanSpec plan) {
        List<RepositorySpec> all = extension.repositories.items
        plan.repositories == null ? all : plan.repositories.unique(false).collect { name -> all.find { it.name == name } }
    }

    /** Reads the extension only when the task needs it. Values set on the task itself win. */
    private static void useDefaults(Project project, MultiRepoExecutionTask task, MultiRepoExtension extension,
                                    Closure<List<RepositorySpec>> repositories, Closure<List<Map>> operations,
                                    Closure<String> failurePolicy) {
        def execution = extension.execution
        task.group = 'multi-repository'
        task.baseDirectoryPath.convention(project.provider { extension.baseDirectory.absolutePath })
        task.repositoriesJson.convention(project.provider {
            repositories().collect { JsonOutputHelper.encode([name: it.name, path: it.path]) }
        })
        task.operationsJson.convention(project.provider { operations().collect { JsonOutputHelper.encode(GitOptions.resolve(it)) } })
        task.failurePolicy.convention(project.provider { failurePolicy() })
        task.verbose.convention(project.provider { execution.verbose })
        task.commandTimeoutSeconds.convention(project.provider { execution.commandTimeoutSeconds })
        task.gradleCommand.convention(project.provider { execution.gradleCommand })
        task.gitExecutable.convention(project.provider { execution.gitExecutable })
        task.environmentJson.convention(project.provider { JsonOutputHelper.encode(execution.environmentText()) })
    }

    private static void registerWorkspaceTasks(Project project, WorkspaceSpec workspace) {
        project.tasks.withType(WorkspaceTask).configureEach { task ->
            task.group = 'workspace'
            task.workspaceValues.convention(project.provider { workspace.values() })
        }
        project.tasks.withType(WorkspaceBuildTask).configureEach { task ->
            task.inheritedArguments.convention(inheritedArguments(project))
            task.scriptEnvironment.convention(project.provider { workspace.scriptEnvironment.collectEntries { name, value -> [(name.toString()): value.toString()] } })
            // The properties of the command line are passed on, and Gradle would reuse an entry that has other ones.
            task.notCompatibleWithConfigurationCache('It passes the command line on to other builds')
        }
        [buildAll  : ['build', 'Builds, tests and publishes the build tool and all repositories, then runs the checks.'],
         installAll: ['install', 'Publishes the build tool, then packages and publishes all repositories, without tests and checks.'],
         testAll   : ['test', 'Runs the tests of all repositories, then the checks.'],
         checkAll  : ['check', 'Runs only the checks: the repositories of type checks, script and tool.'],
         showConfig: ['config', 'Shows the directories and settings that a run uses.']].each { name, definition ->
            project.tasks.register(name, WorkspaceBuildTask) { task ->
                task.mode.set(definition[0])
                task.description = definition[1]
            }
        }
        project.tasks.register('cleanAll', WorkspaceCleanTask) {
            it.mode.set('clean')
            it.description = 'Cleans all repositories, and with --local-repository the local Maven repository.'
        }
        project.tasks.register('runApp', WorkspaceRunTask) {
            it.mode.set('run')
            it.description = 'Publishes what is not in the local repository yet, then runs the service.'
        }
        project.tasks.register('statusAll', WorkspaceStatusTask) { it.description = 'Shows branch, working tree and version of each repository.' }
        project.tasks.register('gitAll', WorkspaceGitTask) { it.description = 'Runs a Git command in every repository: --args="pull".' }
        project.tasks.register('execAll', WorkspaceExecTask) { it.description = 'Runs any command in every repository: --command="...".' }
        project.tasks.register('cloneAll', WorkspaceCloneTask) { it.description = 'Clones every repository that is not in the workspace yet.' }
    }

    /** What the builds of the repositories get from the command line of this one. */
    private static List<String> inheritedArguments(Project project) {
        def start = project.gradle.startParameter
        List<String> arguments = start.projectProperties.collect { name, value -> "-P$name=$value".toString() }
        if (start.offline) arguments << '--offline'
        if (start.refreshDependencies) arguments << '--refresh-dependencies'
        if (start.logLevel == LogLevel.INFO) arguments << '--info'
        if (start.logLevel == LogLevel.DEBUG) arguments << '--debug'
        if (start.showStacktrace != ShowStacktrace.INTERNAL_EXCEPTIONS) arguments << '--stacktrace'
        arguments
    }
}
