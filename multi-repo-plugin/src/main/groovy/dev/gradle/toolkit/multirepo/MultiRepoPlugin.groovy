package dev.gradle.toolkit.multirepo

import dev.gradle.toolkit.multirepo.task.MultiRepoExecutionTask
import dev.gradle.toolkit.multirepo.task.RepositoryLock
import org.gradle.api.Plugin
import org.gradle.api.Project

class MultiRepoPlugin implements Plugin<Project> {
    @Override
    void apply(Project project) {
        def extension = project.extensions.create('multiRepo', MultiRepoExtension, project)
        def repositoryLock = project.gradle.sharedServices.registerIfAbsent('multiRepoRepositoryLock', RepositoryLock) {
            it.maxParallelUsages.set(1)
        }
        project.tasks.withType(MultiRepoExecutionTask).configureEach { it.usesService(repositoryLock) }

        registerTask(project, extension, 'multiRepoGradle', 'Executes configured Gradle tasks in each repository.', 'gradle')
        registerTask(project, extension, 'multiRepoCommand', 'Executes configured shell commands in each repository.', 'command')
        registerTask(project, extension, 'multiRepoGit', 'Executes configured structured Git operations in each repository.', 'git')
        registerTask(project, extension, 'multiRepoGitCommand', 'Executes configured raw Git commands in each repository.', 'gitCommand')
        registerTask(project, extension, 'multiRepoRun', 'Executes all configured operations in each repository.', 'all')
        // Registered as soon as a plan is declared, so that the build script can configure the task by name.
        extension.plans.whenDeclared { PlanSpec plan -> registerPlanTask(project, extension, plan) }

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
}
