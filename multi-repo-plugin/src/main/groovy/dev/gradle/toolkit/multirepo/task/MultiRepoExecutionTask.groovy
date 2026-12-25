package dev.gradle.toolkit.multirepo.task

import dev.gradle.toolkit.multirepo.execution.ExecutionOrchestrator
import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

@DisableCachingByDefault(because = "Runs external commands")
abstract class MultiRepoExecutionTask extends DefaultTask {
    @Input abstract Property<String> getExecutionMode()
    /** Whether a plan selects no repositories on purpose. */
    @Input abstract Property<Boolean> getNothingSelected()
    @Input abstract ListProperty<String> getRepositoriesJson()
    @Input abstract ListProperty<String> getOperationsJson()
    @Input abstract Property<String> getFailurePolicy()
    @Input abstract Property<Boolean> getVerbose()
    @Input abstract Property<Long> getCommandTimeoutSeconds()
    @Input abstract Property<String> getGradleCommand()
    @Input abstract Property<String> getGitExecutable()
    @Input abstract Property<String> getEnvironmentJson()
    @Input abstract Property<String> getBaseDirectoryPath()

    MultiRepoExecutionTask() {
        executionMode.convention('all')
        nothingSelected.convention(false)
        repositoriesJson.convention([])
        operationsJson.convention([])
        failurePolicy.convention('CONTINUE')
        verbose.convention(false)
        commandTimeoutSeconds.convention(900L)
        gradleCommand.convention('gradle')
        gitExecutable.convention('git')
        environmentJson.convention('{}')
    }

    @TaskAction
    void executeOperations() {
        List<Map> repositories = repositoriesJson.get().collect { new JsonSlurper().parseText(it) as Map }
        List<Map> operations = operationsJson.get().collect { new JsonSlurper().parseText(it) as Map }
        if (!(failurePolicy.get() in ['CONTINUE', 'FAIL_FAST'])) {
            throw new GradleException("Unsupported failurePolicy '${failurePolicy.get()}'. Use CONTINUE or FAIL_FAST.")
        }
        if (nothingSelected.get()) {
            logger.lifecycle('[multi-repo] No repositories selected for task {}', path)
            return
        }
        if (repositories.isEmpty()) throw new GradleException('Configure at least one repository in multiRepo.repositories')
        if (operations.isEmpty()) {
            logger.lifecycle('[multi-repo] No operations configured for task {}', path)
            return
        }
        def summary = new ExecutionOrchestrator(logger).execute(
            new File(baseDirectoryPath.get()), repositories, operations, failurePolicy.get(), verbose.get(),
            commandTimeoutSeconds.get(), gradleCommand.get(), gitExecutable.get(), new JsonSlurper().parseText(environmentJson.get()) as Map<String, String>
        )
        if (summary.failed > 0) {
            throw new GradleException("Multi-repository execution completed with ${summary.failed} failure(s). See execution summary above.")
        }
    }
}
