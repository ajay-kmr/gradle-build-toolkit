package dev.gradle.toolkit.multirepo

import org.gradle.testkit.runner.TaskOutcome

import java.nio.file.Files

/** Runs shell, Git and Gradle operations in real repository directories. */
class MultiRepoExecutionSpec extends MultiRepoSpecification {
    def "runs every command in one repository before the next, inside its directory"() {
        given:
        configure '''
            commands {
                command 'echo "first $(basename "$PWD")" >> ../order.txt'
                command 'echo "second $(basename "$PWD")" >> ../order.txt'
            }
        '''

        when:
        def result = build.run('multiRepoCommand')

        then:
        build.read('order.txt').readLines() == ['first core', 'second core', 'first api', 'second api']
        hasSummary(result, 4, 0, 0, 0)
    }

    def "runs commands again when the configuration cache is reused"() {
        given:
        configure "commands { command 'echo run >> runs.txt' }"

        when:
        build.runReusingCache('multiRepoCommand')

        then:
        def runs = build.read('core/runs.txt').readLines().size()
        runs >= 2
        build.read('api/runs.txt').readLines().size() == runs
    }

    def "resolves relative paths against the base directory and accepts paths without a name"() {
        given:
        Files.createDirectories(build.path('elsewhere/web'))
        build.apply('multi-repo', '''
            multiRepo {
                baseDirectory = file('elsewhere')
                repositories { repository('web') }
                commands { command 'touch here.txt' }
            }
        ''')

        when:
        build.run('multiRepoCommand')

        then:
        Files.exists(build.path('elsewhere/web/here.txt'))
    }

    def "passes the configured environment to commands"() {
        given:
        configure '''
            execution { environment = [GREETING: 'hello there'] }
            commands { command 'echo "$GREETING" > greeting.txt' }
        '''

        when:
        build.run('multiRepoCommand')

        then:
        build.read('core/greeting.txt').trim() == 'hello there'
        build.read('api/greeting.txt').trim() == 'hello there'
    }

    def "continues with the next repository after a failure by default, reports it and fails the task"() {
        given:
        configure '''
            commands {
                command 'if [ "$(basename "$PWD")" = core ]; then echo to-stdout; echo to-stderr >&2; exit 7; fi'
                command 'touch after.txt'
            }
        '''

        when:
        def result = build.fail('multiRepoCommand')

        then:
        result.task(':multiRepoCommand').outcome == TaskOutcome.FAILED
        !Files.exists(build.path('core/after.txt'))
        Files.exists(build.path('api/after.txt'))
        result.output.contains('FAILED core')
        result.output.contains('Exit code: 7')
        result.output.contains('stdout:\nto-stdout')
        result.output.contains('stderr:\nto-stderr')
        result.output.contains('SKIPPED core: 1 remaining operation(s), because an earlier one failed')
        hasSummary(result, 2, 1, 1, 0)
    }

    def "prints output once per repository in verbose mode"() {
        given:
        gitRepositories()
        configure '''
            execution { verbose = true }
            git { currentBranch() }
            commands {
                command 'echo from-success'
                command 'echo from-failure; echo from-stderr >&2; exit 1'
            }
        '''

        when:
        def lines = build.fail('multiRepoRun').output.readLines()

        then:
        lines.count { it == 'from-success' } == 2
        lines.count { it == 'from-failure' } == 2
        lines.count { it == 'from-stderr' } == 2
        lines.count { it == 'main' } == 2
    }

    def "still prints the output of a failed command when verbose output is hidden by the log level"() {
        given:
        configure '''
            execution { verbose = true }
            commands { command 'echo from-failure; echo from-stderr >&2; exit 1' }
        '''

        when:
        def lines = build.fail('multiRepoCommand', '--quiet').output.readLines()

        then:
        lines.count { it == 'from-failure' } == 2
        lines.count { it == 'from-stderr' } == 2
    }

    def "stops at the first failure with FAIL_FAST"() {
        given:
        configure '''
            execution { failurePolicy = 'FAIL_FAST' }
            commands {
                command 'exit 1'
                command 'touch after.txt'
            }
        '''

        when:
        def result = build.fail('multiRepoCommand')

        then:
        !Files.exists(build.path('core/after.txt'))
        !Files.exists(build.path('api/after.txt'))
        !result.output.contains('Repository: api')
        hasSummary(result, 0, 1, 0, 0)
    }

    def "reports a missing repository directory and still processes the others"() {
        given:
        Files.delete(build.path('core'))
        configure "commands { command 'touch done.txt' }"

        when:
        def result = build.fail('multiRepoCommand')

        then:
        result.output.contains('FAILED core: repository directory does not exist')
        Files.exists(build.path('api/done.txt'))
        hasSummary(result, 1, 1, 0, 0)
    }

    def "stops a command that exceeds the timeout"() {
        given:
        configure '''
            execution { commandTimeoutSeconds = 1 }
            commands { command 'if [ "$(basename "$PWD")" = core ]; then sleep 60; fi; touch done.txt' }
        '''

        when:
        def result = build.fail('multiRepoCommand')

        then:
        result.output.contains('TIMED OUT core: Command timed out after 1s')
        !Files.exists(build.path('core/done.txt'))
        Files.exists(build.path('api/done.txt'))
        hasSummary(result, 1, 1, 0, 1)
    }

    def "runs structured Git operations in every repository"() {
        given:
        gitRepositories()
        ['core', 'api'].each { build.file("$it/tracked.txt", 'changed') }
        configure '''
            git {
                createBranch { branch = 'feature/one' }
                commit { all = true; message = 'Change it; $(touch injected)' }
                currentBranch()
                log { count = 1 }
            }
        '''

        when:
        def result = build.run('multiRepoGit')

        then:
        ['core', 'api'].every { build.read("$it/.git/HEAD").trim() == 'ref: refs/heads/feature/one' }
        ['core', 'api'].every { !Files.exists(build.path("$it/injected")) }
        result.output.readLines().count { it == 'feature/one' } == 2
        result.output.readLines().count { it ==~ /[0-9a-f]+ Change it; \$\(touch injected\)/ } == 2
        hasSummary(result, 8, 0, 0, 0)
    }

    def "reports a Git operation that lacks a required value"() {
        given:
        gitRepositories()
        configure 'git { checkout() }'

        when:
        def result = build.fail('multiRepoGit')

        then:
        result.output.contains("FAILED core: Git operation 'checkout' requires 'branch'")
        hasSummary(result, 0, 2, 0, 0)
    }

    def "runs raw Git commands with quoted arguments, with or without the git prefix"() {
        given:
        gitRepositories()
        configure '''
            gitCommands {
                command 'git tag -a v1 -m "First release"'
                command "tag -a v2 -m 'Second release'"
                command 'tag -n --list'
            }
        '''

        when:
        def result = build.run('multiRepoGitCommand')

        then:
        result.output.readLines().count { it ==~ /v1\s+First release/ } == 2
        result.output.readLines().count { it ==~ /v2\s+Second release/ } == 2
        hasSummary(result, 6, 0, 0, 0)
    }

    def "runs available Gradle tasks and skips missing ones without failing"() {
        given:
        ['core', 'api'].each { build.file("$it/settings.gradle", "rootProject.name = '$it'") }
        build.file('core/build.gradle', "tasks.register('hello') { doLast { file('hello.txt').text = 'core' } }")
        build.file('api/build.gradle', '')
        configure """
            execution {
                failurePolicy = 'FAIL_FAST'
                $REAL_GRADLE
            }
            gradle { tasks = ['hello', 'absent'] }
        """

        when:
        def result = build.run('multiRepoGradle')

        then:
        build.read('core/hello.txt') == 'core'
        result.output.contains("SKIPPED core: Gradle task 'absent' was not found")
        result.output.contains("SKIPPED api: Gradle task 'hello' was not found")
        hasSummary(result, 1, 0, 3, 0)
    }

    def "reports a Gradle build that cannot be configured as failed, not skipped"() {
        given:
        ['core', 'api'].each { build.file("$it/settings.gradle", "rootProject.name = '$it'") }
        build.file('core/build.gradle', "throw new GradleException('broken build')")
        build.file('api/build.gradle', "tasks.register('hello')")
        configure """
            execution { $REAL_GRADLE }
            gradle { tasks = ['hello'] }
        """

        when:
        def result = build.fail('multiRepoGradle')

        then:
        result.output.contains('FAILED core: Gradle task pre-check failed')
        result.output.contains('broken build')
        hasSummary(result, 1, 1, 0, 0)
    }

    def "prefers the Gradle Wrapper of a repository"() {
        given: 'a wrapper that lists one task when probed and otherwise records its arguments'
        ['core', 'api'].each {
            build.file("$it/gradlew", '''#!/bin/sh
for a in "$@"; do
    case "$a" in -DmultiRepo.probeFile=*) echo task hello > "${a#*=}"; exit 0;; esac
done
echo "$@" > wrapper.args
''')
        }
        configure '''
            execution { gradleCommand = 'no-such-gradle' }
            gradle { tasks = ['hello'] }
        '''

        when:
        def result = build.run('multiRepoGradle')

        then:
        build.read('core/wrapper.args').trim().endsWith(' hello')
        build.read('api/wrapper.args').trim().endsWith(' hello')

        and: 'a wrapper that is not executable stays that way'
        !Files.isExecutable(build.path('core/gradlew'))
        hasSummary(result, 2, 0, 0, 0)
    }

    def "runs a plan only in its repositories, in declaration order"() {
        given:
        gitRepositories()
        configure '''
            commands { command 'touch not-in-plan.txt' }
            plans {
                plan('tag-it') {
                    repositories = ['api']
                    commands { command 'echo planned > planned.txt' }
                    gitCommands { command 'add planned.txt' }
                    git { commit { message = 'Planned' } }
                }
            }
        '''

        when:
        def result = build.run('multiRepoPlanTagIt')

        then:
        build.git('-C', 'api', 'cat-file', '-e', 'HEAD:planned.txt')
        !Files.exists(build.path('core/planned.txt'))
        !Files.exists(build.path('api/not-in-plan.txt'))
        hasSummary(result, 3, 0, 0, 0)
    }

    def "multiRepoRun runs all kinds of operations in declaration order"() {
        given:
        gitRepositories()
        configure '''
            git { createBranch { branch = 'work' } }
            commands { command 'git branch --show-current > branch.txt' }
            gitCommands { command 'checkout main' }
        '''

        when:
        def result = build.run('multiRepoRun')

        then:
        ['core', 'api'].every { build.read("$it/branch.txt").trim() == 'work' }
        ['core', 'api'].every { build.read("$it/.git/HEAD").trim() == 'ref: refs/heads/main' }
        hasSummary(result, 6, 0, 0, 0)
    }

    def "rejects two repositories with the same directory"() {
        given:
        build.apply('multi-repo', """
            multiRepo {
                repositories {
                    repository('core', 'core')
                    repository('again', './api/../core')
                }
                commands { command 'touch ran.txt' }
            }
        """)

        when:
        def result = build.fail('multiRepoCommand')

        then:
        result.output.contains('The same repository path has been configured more than once')
        !Files.exists(build.path('core/ran.txt'))
    }

    def "rejects plan names that give the same task name"() {
        given:
        configure '''
            plans {
                plan('tag-it') { commands { command 'touch ran.txt' } }
                plan('tag_it') { commands { command 'touch ran.txt' } }
            }
        '''

        when:
        def result = build.fail('multiRepoPlanTagIt')

        then:
        result.output.contains('Plan names produce duplicate Gradle task names')
    }
}
