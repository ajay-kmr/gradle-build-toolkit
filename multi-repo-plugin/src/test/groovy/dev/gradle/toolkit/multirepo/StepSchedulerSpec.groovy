package dev.gradle.toolkit.multirepo

import dev.gradle.toolkit.multirepo.workspace.StepProcess
import dev.gradle.toolkit.multirepo.workspace.StepResult
import dev.gradle.toolkit.multirepo.workspace.StepScheduler
import dev.gradle.toolkit.multirepo.workspace.WorkspaceRepository
import org.gradle.api.logging.Logging
import spock.lang.IgnoreIf
import spock.lang.Specification
import spock.lang.TempDir
import spock.util.concurrent.PollingConditions

@IgnoreIf({ os.windows })
class StepSchedulerSpec extends Specification {
    @TempDir
    File directory

    def 'an interrupt stops everything that runs, with #jobs at a time'() {
        given:
        def repositories = ['a', 'b'].collect { new WorkspaceRepository(name: it, type: 'library', directory: directory) }
        def scheduler = new StepScheduler(Logging.getLogger('test'), jobs)
        boolean interrupted = false
        Thread thread = Thread.start {
            try {
                scheduler.run(repositories, true, { repository, line, forks ->
                    StepProcess.run(directory, ['sh', '-c', "echo \$\$ > ${repository.name}.pid; sleep 60 & wait"], [:], line)
                    new StepResult(name: repository.name, step: 'x', ok: true)
                }) { }
            } catch (InterruptedException ignored) {
                interrupted = true
            }
        }
        def soon = new PollingConditions(timeout: 10)

        when:
        soon.eventually { assert pids().size() == jobs }
        List<Long> started = pids()
        thread.interrupt()
        thread.join(15000)

        then:
        interrupted
        soon.eventually { assert started.every { !ProcessHandle.of(it).present } }
        pids().size() == jobs

        where:
        jobs << [1, 2]
    }

    private List<Long> pids() {
        directory.listFiles().findAll { it.name.endsWith('.pid') && it.text.trim() }.collect { it.text.trim() as Long }
    }
}
