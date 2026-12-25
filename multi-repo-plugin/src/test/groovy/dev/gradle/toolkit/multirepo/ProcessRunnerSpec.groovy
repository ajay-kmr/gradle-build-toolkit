package dev.gradle.toolkit.multirepo

import dev.gradle.toolkit.multirepo.process.ProcessRunner
import org.gradle.api.logging.Logging
import spock.lang.Specification
import spock.lang.TempDir

import java.util.concurrent.TimeUnit

class ProcessRunnerSpec extends Specification {
    @TempDir
    File directory

    def "keeps the end of long output"() {
        when:
        def result = new ProcessRunner(Logging.getLogger('test'), false, 60)
                .shell(new File('.'), 'echo beginning; seq 1 500000; echo the final error')

        then:
        result.stdout.length() < 1_100_000
        result.stdout.startsWith('[earlier output truncated]')
        result.stdout.trim().endsWith('the final error')
        !result.stdout.contains('beginning')
    }

    def "on Windows, cmd.exe gets a shell command in an extra pair of quotes"() {
        expect:
        ProcessRunner.shellCommand('"C:\\Program Files\\x.exe" "some arg"', true) ==
                ['cmd.exe', '/s', '/c', '""C:\\Program Files\\x.exe" "some arg""']
        ProcessRunner.shellCommand('echo "a b"', false) == ['/bin/sh', '-c', 'echo "a b"']
    }

    def "a command that times out can clean up and does not go on"() {
        when:
        def result = runner(1).shell(directory, "trap 'touch cleaned.txt; exit 1' TERM; sleep 60 & wait; touch after.txt")

        then:
        result.status == 'TIMED_OUT'
        new File(directory, 'cleaned.txt').exists()
        !new File(directory, 'after.txt').exists()
    }

    def "kills a command that ignores the request to stop"() {
        when:
        def result = runner(1).shell(directory, "trap '' TERM; echo \$\$ > pid.txt; sleep 60; sleep 60")

        then:
        result.status == 'TIMED_OUT'
        ProcessHandle.of(new File(directory, 'pid.txt').text.trim() as long)
                .ifPresent { it.onExit().get(5, TimeUnit.SECONDS) }
    }

    private static ProcessRunner runner(long timeoutSeconds) {
        new ProcessRunner(Logging.getLogger('test'), false, timeoutSeconds)
    }
}
