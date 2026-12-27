package dev.gradle.toolkit.multirepo.workspace

import java.util.concurrent.ExecutorCompletionService
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** Runs a step in several repositories, those that do not need each other at the same time. */
class StepScheduler {
    /** Gradle ends a daemon 10 seconds after a build was cancelled, so what runs has to be stopped before that. */
    private static final long STOP_SECONDS = 8

    final logger
    final int jobs

    StepScheduler(logger, int jobs) {
        this.logger = logger
        this.jobs = jobs
    }

    /**
     * Returns whether every step succeeded. After a failure nothing new starts, and what runs is finished.
     *
     * @param ordered whether a repository waits for those it needs
     * @param step called with the repository, a closure for each line of output, and the test JVMs it may use or null
     * @param finished called on this thread with each result
     */
    boolean run(List<WorkspaceRepository> plan, boolean ordered, Closure<StepResult> step, Closure finished) {
        if (jobs == 1 || plan.size() <= 1) {
            for (repository in plan) {
                StepResult result = step.call(repository, { String line -> logger.lifecycle(line) }, null)
                finished.call(result)
                if (!result.ok) return false
            }
            return true
        }
        ExecutorService pool = Executors.newFixedThreadPool(jobs)
        def completed = new ExecutorCompletionService<Map>(pool)
        File logs = File.createTempDir('multi-repo-', '')
        List<WorkspaceRepository> waiting = plan.toList()
        Map<String, WorkspaceRepository> unfinished = plan.collectEntries { [(it.name): it] }
        int active = 0
        boolean success = true
        try {
            while (true) {
                for (repository in waiting.toList()) {
                    if (!success || active >= jobs) break
                    if (ordered && repository.needs.any { it in unfinished }) continue
                    waiting.remove(repository)
                    active++
                    boolean alone = ordered && unfinished.values().every { it.is(repository) || repository.name in it.needs }
                    Integer forks = alone ? null : Math.max(1, Runtime.runtime.availableProcessors().intdiv(2).intdiv(jobs))
                    File log = new File(logs, repository.name + '.log')
                    logger.lifecycle('==> {}: started, output in {} until it ends', repository.name, log)
                    WorkspaceRepository current = repository
                    completed.submit {
                        log.withWriter('UTF-8') { writer ->
                            [repository: current, log: log, result: step.call(current, { String line -> writer.write(line + '\n'); writer.flush() }, forks)]
                        }
                    }
                }
                if (!active) return success
                Map done = completed.take().get()
                active--
                unfinished.remove(done.repository.name)
                done.log.eachLine('UTF-8') { String line -> logger.lifecycle(line) }
                done.log.delete()
                finished.call(done.result)
                if (!done.result.ok) success = false
            }
        } finally {
            pool.shutdownNow()
            boolean interrupted = Thread.interrupted()
            try {
                pool.awaitTermination(STOP_SECONDS, TimeUnit.SECONDS)
            } catch (InterruptedException ignored) {
                interrupted = true
            }
            if (interrupted) Thread.currentThread().interrupt()
            logs.deleteDir()
        }
    }
}
