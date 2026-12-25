package dev.gradle.toolkit.multirepo

import java.nio.file.Files

/** How values of the build script reach the tasks. */
class MultiRepoConfigurationSpec extends MultiRepoSpecification {

    def "a plan with an empty selection runs nowhere"() {
        given:
        configure "plans { plan('none') { repositories = [].findAll { true }; commands { command 'touch ran.txt' } } }"

        when:
        def result = build.run('multiRepoPlanNone')

        then:
        ['core', 'api'].every { !Files.exists(build.path("$it/ran.txt")) }
        result.output.contains('No repositories selected for task :multiRepoPlanNone')
    }

    def "a plan without a selection runs in all repositories"() {
        given:
        configure "plans { plan('all') { commands { command 'touch ran.txt' } } }"

        when:
        build.run('multiRepoPlanAll')

        then:
        ['core', 'api'].every { Files.exists(build.path("$it/ran.txt")) }
    }

    def "a plan can select repositories with interpolated names, and rejects unknown ones"() {
        given:
        configure '''
            plans { plan('one') { repositories = ["${'co'}re"]; commands { command 'touch ran.txt' } } }
        '''

        when:
        build.run('multiRepoPlanOne')

        then:
        Files.exists(build.path('core/ran.txt'))
        !Files.exists(build.path('api/ran.txt'))

        when:
        configure "plans { plan('one') { repositories = ['nope'] } }"

        then:
        build.fail('help').output.contains("Plan 'one' references unknown repositories: [nope]")
    }

    def "plan tasks can be configured by name in the build script"() {
        given: 'the plan is declared before the repositories'
        build.apply('multi-repo', '''
            multiRepo {
                plans { plan('later') { commands { command 'echo later >> ../order.txt' } } }
                commands { command 'echo first >> ../order.txt' }
            }
            tasks.named('multiRepoPlanLater') { mustRunAfter 'multiRepoCommand' }
            multiRepo.repositories { repository('core', 'core') }
        ''')

        when:
        build.run('multiRepoPlanLater', 'multiRepoCommand')

        then:
        build.read('order.txt').readLines() == ['first', 'later']
    }

    def "settings of a task win over the multiRepo block"() {
        given:
        configure "commands { command 'echo streamed; exit 1' }",
                "tasks.named('multiRepoCommand') { failurePolicy = 'FAIL_FAST'; verbose = true }"

        when:
        def result = build.fail('multiRepoCommand')

        then:
        result.output.contains('policy=FAIL_FAST')
        result.output.readLines().contains('streamed')
        !result.output.contains('Repository: api')

        when:
        configure "commands { command 'true' }", "tasks.named('multiRepoCommand') { failurePolicy = 'STOP' }"

        then:
        build.fail('multiRepoCommand').output.contains("Unsupported failurePolicy 'STOP'. Use CONTINUE or FAIL_FAST.")
    }

    def "Git options and environment values accept providers"() {
        given:
        gitRepositories()
        build.file('gradle.properties', build.read('gradle.properties') + 'msg=From provider\nstageAll=false\n')
        configure '''
            execution { environment = [MSG: providers.gradleProperty('msg')] }
            commands { command 'echo "$MSG" > new.txt; git add new.txt; echo changed > tracked.txt' }
            git { commit { message = providers.gradleProperty('msg'); all = providers.gradleProperty('stageAll') } }
        '''

        when:
        build.run('multiRepoRun')

        then:
        ['core', 'api'].every { build.read("$it/.git/logs/HEAD").trim().endsWith('commit: From provider') }
        build.read('core/new.txt').trim() == 'From provider'

        and: 'the text false does not count as true'
        build.git('-C', 'core', 'diff', '--quiet', 'HEAD~1', 'HEAD', '--', 'tracked.txt')
    }

    def "rejects Git option values of the wrong kind: #value"() {
        given:
        configure "git { commit { $value } }"

        expect:
        build.fail('help').output.contains(message)

        where:
        value                        | message
        "message = ['a']"            | "Git option 'message' must be text, a number or a boolean"
        "message = null"             | "Git option 'message' must not be null"
        "all = 'yes'; message = 'a'" | "Git option 'all' must be true or false"
    }

    def "a plan runs its repositories in the order in which it lists them"() {
        given:
        configure """
            plans { plan('order') {
                repositories = ['api', 'core', 'api']
                commands { command 'basename "\$PWD" >> ../order.txt' }
            } }
        """

        when:
        build.run('multiRepoPlanOrder')

        then:
        build.read('order.txt').readLines() == ['api', 'core']
    }

    def "runs operations configured without a block, in the order of declaration"() {
        given:
        gitRepositories()
        configure """
            commands.command 'echo one'
            git.currentBranch()
            commands { command 'echo two' }
            gitCommands.command 'log -1 --format=%s'
            plans { plan('direct') { commands.command 'echo planned' } }
            execution { verbose = true }
        """

        when:
        def lines = build.run('multiRepoRun').output.readLines()

        then:
        lines.findAll { it in ['one', 'main', 'two', 'Initial', 'planned'] } == ['one', 'main', 'two', 'Initial'] * 2

        when:
        lines = build.run('multiRepoPlanDirect').output.readLines()

        then: 'operations of a plan stay in the plan'
        lines.findAll { it in ['one', 'main', 'two', 'Initial', 'planned'] } == ['planned'] * 2
    }

    def "the last tasks of a gradle block win, and separate blocks add up"() {
        given:
        ['core', 'api'].each {
            build.file("$it/settings.gradle", "rootProject.name = '$it'")
            build.file("$it/build.gradle", """
                ['a', 'b', 'c', 'd'].each { name ->
                    tasks.register(name) { doLast { file('ran.txt') << name + findProperty('x') + ' ' } }
                }
            """)
        }
        configure """
            execution { $REAL_GRADLE }
            gradle { tasks = ['a']; arguments = ['-Px=1']; tasks = ['b'] }
            gradle { tasks = ['c']; tasks = [] }
            gradle.tasks = ['d']
            gradle.arguments = ['-Px=2']
        """

        when:
        build.run('multiRepoGradle')

        then:
        ['core', 'api'].every { build.read("$it/ran.txt") == 'b1 d2 ' }
    }

    def "rejects Gradle arguments without tasks outside a block"() {
        given:
        configure "gradle.arguments = ['--offline']"

        expect:
        build.fail('help').output.contains('gradle.arguments needs tasks in the same gradle block')
    }

    def "an unset environment provider fails only the tasks that need it"() {
        given:
        configure """
            execution { environment = [TOKEN: providers.gradleProperty('token')] }
            commands { command 'echo "\$TOKEN" > token.txt' }
        """

        expect:
        build.run('help')
        build.fail('multiRepoCommand').output.contains("execution.environment value 'TOKEN' is not set")

        when:
        build.run('multiRepoCommand', '-Ptoken=abc')

        then:
        build.read('core/token.txt').trim() == 'abc'
    }

    def "verbose = #value streams output: #streamed"() {
        given:
        configure "execution { verbose = $value }; commands { command 'echo from-command' }"

        expect:
        build.run('multiRepoCommand', '-Pyes=true', '-Pno=false').output.readLines().contains('from-command') == streamed

        where:
        value                                | streamed
        "'false'"                            | false
        "'true'"                             | true
        "project.findProperty('no')"         | false
        "project.findProperty('unset')"      | false
        "providers.gradleProperty('no')"     | false
        "providers.gradleProperty('yes')"    | true
        "providers.gradleProperty('unset')"  | false
        "provider { true }"                  | true
    }

    def "rejects a verbose value that is not a boolean"() {
        given:
        configure "execution { verbose = 'yes' }"

        expect:
        build.fail('help').output.contains("execution.verbose must be true or false, but was 'yes'")
    }

    def "an unset Git option provider fails only the tasks that need it"() {
        given:
        gitRepositories()
        ['core', 'api'].each { build.file("$it/tracked.txt", 'changed') }
        configure """
            commands { command 'true' }
            git { commit { all = providers.gradleProperty('all'); message = providers.gradleProperty('msg') } }
        """

        expect:
        build.run('help')
        build.run('multiRepoCommand')
        build.fail('multiRepoGit', '-Pall=true').output.contains("Git option 'message' is not set")
        build.fail('multiRepoGit', '-Pall=yes', '-Pmsg=Late').output.contains("Git option 'all' must be true or false")

        when:
        build.run('multiRepoGit', '-Pall=true', '-Pmsg=Late')

        then:
        ['core', 'api'].every { build.read("$it/.git/logs/HEAD").trim().endsWith('commit: Late') }
    }

    def "rejects an operation in the wrong block: #block"() {
        given:
        configure block

        expect:
        build.fail('help').output.contains(message)

        where:
        block                              | message
        "commands { status() }"            | "'status' is not supported in a commands block. Use it in a git block."
        "commands { tasks = ['build'] }"   | "'tasks' is not supported in a commands block. Use it in a gradle block."
        "git { command 'fetch --all' }"    | "'command' is not supported in a git block. Use it in a commands or gitCommands block."
        "gitCommands { fetch() }"          | "'fetch' is not supported in a gitCommands block. Use it in a git block."
        "plans { plan('p') { gradle { command 'x' } } }" | "'command' is not supported in a gradle block."
    }

    def "text settings accept providers"() {
        given:
        gitRepositories()
        build.file('fake-git', '#!/bin/sh\necho "fake git"\n')
        build.file('fake-gradle', '#!/bin/sh\necho "fake gradle"; exit 1\n')
        ['fake-git', 'fake-gradle'].each { build.path(it).toFile().setExecutable(true) }
        configure """
            execution {
                verbose = true
                gitExecutable = providers.gradleProperty('git')
                gradleCommand = providers.gradleProperty('gradleCommand')
                failurePolicy = providers.gradleProperty('policy')
            }
            git { currentBranch() }
            gradle { tasks = ['any'] }
            plans { plan('own') { failurePolicy = providers.gradleProperty('planPolicy'); commands { command 'false' } } }
        """
        def fake = { build.path(it).toString() }

        expect: 'unset providers mean the defaults'
        build.run('multiRepoGit').output.readLines().count { it == 'main' } == 2
        build.run('multiRepoGit', "-Pgit=${fake('fake-git')}").output.readLines().count { it == 'fake git' } == 2

        when:
        def result = build.fail('multiRepoGradle', "-PgradleCommand=${fake('fake-gradle')}", '-Ppolicy=FAIL_FAST')

        then:
        result.output.readLines().count { it == 'fake gradle' } == 1
        result.output.contains('policy=FAIL_FAST')

        and: 'a plan falls back to the execution block'
        build.fail('multiRepoPlanOwn', '-Ppolicy=FAIL_FAST').output.contains('policy=FAIL_FAST')
        build.fail('multiRepoPlanOwn', '-Ppolicy=FAIL_FAST', '-PplanPolicy=CONTINUE').output.contains('policy=CONTINUE')

        and: 'a wrong value fails only the task'
        build.run('help', '-Ppolicy=STOP')
        build.fail('multiRepoGit', '-Ppolicy=STOP').output.contains("Unsupported failurePolicy 'STOP'")
    }

    def "rejects an unsupported failure policy early: #script"() {
        given:
        configure script

        expect:
        build.fail('help').output.contains(message)

        where:
        script                                         | message
        "execution { failurePolicy = 'STOP' }"         | "Unsupported failurePolicy 'STOP'. Use CONTINUE or FAIL_FAST."
        "plans { plan('p') { failurePolicy = 'STOP' } }" | "Unsupported failurePolicy 'STOP' in plan 'p'. Use CONTINUE or FAIL_FAST."
    }
}
