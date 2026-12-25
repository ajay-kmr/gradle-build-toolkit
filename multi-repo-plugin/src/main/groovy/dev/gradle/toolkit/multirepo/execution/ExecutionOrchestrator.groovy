package dev.gradle.toolkit.multirepo.execution

import dev.gradle.toolkit.multirepo.RepositoryPaths
import dev.gradle.toolkit.multirepo.git.GitExecutor
import dev.gradle.toolkit.multirepo.git.RawGitArguments
import dev.gradle.toolkit.multirepo.gradle.GradleTaskExecutor
import dev.gradle.toolkit.multirepo.process.ProcessRunner

class ExecutionOrchestrator {
    final logger
    ExecutionOrchestrator(logger) { this.logger = logger }

    Map execute(File baseDirectory, List<Map> repositories, List<Map> operations,
                String failurePolicy, boolean verbose, long timeoutSeconds,
                String gradleCommand, String gitExecutable, Map<String, String> environment) {
        int successful = 0
        int failed = 0
        int skipped = 0
        int timedOut = 0
        int attempted = 0
        long started = System.currentTimeMillis()

        logger.lifecycle('[multi-repo] Starting execution: repositories={}, operations per repository={}, policy={}',
                repositories.size(), operations.size(), failurePolicy)

        def processRunner = new ProcessRunner(logger, verbose, timeoutSeconds, environment)
        def gradleExecutor = new GradleTaskExecutor(processRunner, gradleCommand)
        def gitExecutor = new GitExecutor(processRunner, gitExecutable)
        boolean stop = false
        // In verbose mode the process runner has already logged the output, unless the log level hid it.
        boolean alreadyLogged = verbose && logger.lifecycleEnabled

        repositories.each { repository ->
            if (stop) return
            File directory = RepositoryPaths.resolve(baseDirectory, repository.path as String)

            logger.lifecycle('\n[multi-repo] Repository: {} ({})', repository.name, directory)
            if (!directory.isDirectory()) {
                failed++
                logger.error('[multi-repo] FAILED {}: repository directory does not exist or is not a directory: {}', repository.name, directory)
                if (failurePolicy == 'FAIL_FAST') stop = true
                return
            }

            // Later operations usually depend on earlier ones, so a failure ends this repository in either policy.
            boolean repositoryFailed = false
            operations.eachWithIndex { operation, index ->
                if (repositoryFailed) return
                attempted++
                int failedBefore = failed
                String type = operation.type as String
                Map result
                try {
                    switch (type) {
                        case 'gradle': result = gradleExecutor.execute(directory, operation); break
                        case 'command': result = processRunner.shell(directory, operation.command as String); break
                        case 'git': result = gitExecutor.execute(directory, operation); break
                        case 'gitCommand':
                            List<String> args = RawGitArguments.parse(operation.command as String)
                            if (args && args.first() == 'git') args = args.drop(1)
                            result = processRunner.git(directory, [gitExecutable, '-C', directory.absolutePath] + args)
                            break
                        default: result = [status: 'FAILED', message: "Unsupported operation type '${type}'"]
                    }
                } catch (InterruptedException exception) {
                    // The build was cancelled or the task timed out: start nothing else.
                    Thread.currentThread().interrupt()
                    throw exception
                } catch (Exception exception) {
                    result = [status: 'FAILED', message: exception.message ?: exception.toString()]
                }

                result.warnings.each { logger.warn('[multi-repo] {}: {}', repository.name, it) }
                List<String> skippedTasks = (result.skippedTasks ?: []) as List<String>
                skippedTasks.each { taskName ->
                    skipped++
                    logger.warn("[multi-repo] SKIPPED {}: Gradle task '{}' was not found", repository.name, taskName)
                }
                switch (result.status) {
                    case 'SUCCESS':
                        successful++
                        logger.lifecycle('[multi-repo] SUCCESS {}: {}', repository.name, result.message ?: operation)
                        if (!verbose && (type == 'git' || type == 'gitCommand') && result.stdout) logger.lifecycle(result.stdout)
                        break
                    case 'SKIPPED':
                        if (!skippedTasks) skipped++
                        logger.warn('[multi-repo] SKIPPED {}: {}', repository.name, result.message)
                        break
                    case 'TIMED_OUT':
                        timedOut++
                        failed++
                        logger.error('[multi-repo] TIMED OUT {}: {}', repository.name, result.message)
                        if (!alreadyLogged) logOutput(result)
                        break
                    default:
                        failed++
                        logger.error('[multi-repo] FAILED {}: {}', repository.name, result.message)
                        if (result.exitCode != null) logger.error('[multi-repo] Exit code: {}', result.exitCode)
                        if (!alreadyLogged) logOutput(result)
                }
                if (failed > failedBefore) {
                    repositoryFailed = true
                    int remaining = operations.size() - index - 1
                    if (failurePolicy == 'FAIL_FAST') {
                        stop = true
                    } else if (remaining > 0) {
                        skipped += remaining
                        logger.warn('[multi-repo] SKIPPED {}: {} remaining operation(s), because an earlier one failed', repository.name, remaining)
                    }
                    if (gitExecutor.hasUnrestoredStash(directory)) {
                        logger.warn('[multi-repo] {}: changes saved by stash() are still in the stash. Restore them with: git stash pop', repository.name)
                    }
                }
            }
        }

        long duration = System.currentTimeMillis() - started
        logger.lifecycle('\n[multi-repo] Execution summary')
        logger.lifecycle('[multi-repo] Repositories: {} | Operations attempted: {}', repositories.size(), attempted)
        logger.lifecycle('[multi-repo] Successful: {} | Failed: {} | Skipped: {} | Timed out: {}', successful, failed, skipped, timedOut)
        logger.lifecycle('[multi-repo] Duration: {} ms', duration)
        [successful: successful, failed: failed, skipped: skipped, timedOut: timedOut,
         attempted: attempted, durationMillis: duration]
    }

    private void logOutput(Map result) {
        if (result.stdout) logger.error('[multi-repo] stdout:\n{}', result.stdout)
        if (result.stderr) logger.error('[multi-repo] stderr:\n{}', result.stderr)
    }
}
