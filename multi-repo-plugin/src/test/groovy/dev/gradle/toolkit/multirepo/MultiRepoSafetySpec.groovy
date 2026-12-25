package dev.gradle.toolkit.multirepo

import java.nio.file.Files
import java.util.concurrent.TimeUnit

/** Cases where a mistake would run the wrong thing, run it in the wrong place, or hang. */
class MultiRepoSafetySpec extends MultiRepoSpecification {

    def "Git options can use properties of the build script"() {
        given:
        gitRepositories()
        ['core', 'api'].each { build.file("$it/tracked.txt", 'changed') }
        build.file('gradle.properties', build.read('gradle.properties') + 'branch=release\n')
        configure '''
            git {
                createBranch { branch = branch }
                commit { all = true; message = "Release ${version}" }
            }
            gitCommands { command 'log -1 --format=%D:%s' }
        '''
        // The version must be set before the multiRepo block reads it.
        build.file('build.gradle', build.read('build.gradle').replace('multiRepo {', "version = '1.2'\nmultiRepo {"))

        when:
        def result = build.run('multiRepoRun')

        then:
        result.output.readLines().count { it == 'HEAD -> release:Release 1.2' } == 2
    }

    def "rejects unknown Git options: #operation"() {
        given:
        configure "git { $operation }"

        when:
        def result = build.fail('help')

        then:
        result.output.contains(message)

        where:
        operation                                 | message
        'pull { rebase = true }'                  | "Unknown option 'rebase' for Git operation 'pull'. Supported options: remote, branch"
        "commit { amend = true; message = 'x' }"  | "Unknown option 'amend' for Git operation 'commit'. Supported options: all, message"
    }

    def "stashPop does not restore an older stash when stash saved nothing"() {
        given: 'an old stash in both repositories, and a new change only in api'
        gitRepositories()
        ['core', 'api'].each {
            build.file("$it/tracked.txt", 'old work')
            build.git('-C', it, 'stash', 'push', '-q', '-m', 'old')
        }
        build.file('api/tracked.txt', 'new work')
        configure 'git { stash(); stashPop() }'

        when:
        def result = build.run('multiRepoGit')

        then:
        build.read('core/tracked.txt') == 'original'
        build.read('api/tracked.txt') == 'new work'
        ['core', 'api'].every { build.read("$it/.git/logs/refs/stash").readLines().size() == 1 }
        result.output.contains('SKIPPED core: ')
        hasSummary(result, 3, 0, 1, 0)
    }

    def "stashPop alone restores the newest stash"() {
        given:
        gitRepositories()
        ['core', 'api'].each {
            build.file("$it/tracked.txt", 'work')
            build.git('-C', it, 'stash', 'push', '-q')
        }
        configure 'git { stashPop() }'

        when:
        build.run('multiRepoGit')

        then:
        ['core', 'api'].every { build.read("$it/tracked.txt") == 'work' }
    }

    def "an interrupted run stops its process and starts nothing else"() {
        given:
        configure '''
            commands {
                command 'echo $$ > pid.txt; sleep 60'
                command 'touch after.txt'
            }
        ''', "tasks.named('multiRepoCommand') { timeout = Duration.ofSeconds(3) }"
        build.file('build.gradle', 'import java.time.Duration\n' + build.read('build.gradle'))

        when:
        def result = build.fail('multiRepoCommand')

        then:
        result.output.contains('Timeout has been exceeded')
        !Files.exists(build.path('core/after.txt'))
        !Files.exists(build.path('api/pid.txt'))
        !Files.exists(build.path('api/after.txt'))
        ProcessHandle.of(build.read('core/pid.txt').trim() as long)
                .ifPresent { it.onExit().get(5, TimeUnit.SECONDS) }
    }

    def "two multi-repo tasks never run at the same time"() {
        given: 'commands that fail when the other task is in the middle of one'
        configure '''
            commands { command 'mkdir ../busy && sleep 1 && rmdir ../busy' }
            plans { plan('other') { commands { command 'mkdir ../busy && sleep 1 && rmdir ../busy' } } }
        '''

        expect:
        build.run('multiRepoCommand', 'multiRepoPlanOther', '--max-workers=4')
    }

    def "ignores the repository variables that Git sets for hooks"() {
        given:
        gitRepositories()
        build.env('GIT_DIR', build.path('core/.git').toString())
        build.env('GIT_INDEX_FILE', build.path('core/.git/index').toString())
        build.env('GIT_WORK_TREE', build.path('core').toString())
        configure '''
            gitCommands { command 'rev-parse --absolute-git-dir' }
            commands { command 'echo "index:$GIT_INDEX_FILE."' }
            execution { verbose = true }
        '''

        when:
        def lines = build.run('multiRepoRun').output.readLines()

        then:
        ['core', 'api'].every { repository ->
            lines.count { it == build.path("$repository/.git").toRealPath().toString() } == 1
        }
        lines.count { it == 'index:.' } == 2
    }

    def "rejects one directory given as a relative and an absolute path"() {
        given:
        build.apply('multi-repo', """
            multiRepo {
                repositories {
                    repository('core', 'core')
                    repository('again', '${build.path('core')}')
                }
                commands { command 'true' }
            }
        """)

        expect:
        build.fail('multiRepoCommand').output.contains('The same repository path has been configured more than once')
    }

    def "a build without repositories works until a multi-repo task runs"() {
        given:
        build.apply('multi-repo', '')

        expect:
        build.run('help')
        build.fail('multiRepoRun').output.contains('Configure at least one repository in multiRepo.repositories')
    }

    def "does not wait for a background process that a command leaves running"() {
        given:
        configure """
            execution { commandTimeoutSeconds = 60 }
            commands { command '(sleep 25; touch ended.txt) & echo started' }
        """

        when:
        def result = build.run('multiRepoCommand')

        then:
        !Files.exists(build.path('core/ended.txt'))
        hasSummary(result, 2, 0, 0, 0)
    }

    def "a command that reads input sees the end of it"() {
        given:
        configure '''
            execution { commandTimeoutSeconds = 5 }
            commands { command 'cat; touch done.txt' }
        '''

        when:
        build.run('multiRepoCommand')

        then:
        Files.exists(build.path('api/done.txt'))
    }

    def "environment values may be booleans and numbers but not null"() {
        given:
        configure '''
            execution { environment = [CI: true, PORT: 8080] }
            commands { command 'echo "$CI $PORT" > env.txt' }
        '''

        when:
        build.run('multiRepoCommand')

        then:
        build.read('core/env.txt').trim() == 'true 8080'

        when:
        configure 'execution { environment = [TOKEN: null] }'

        then:
        build.fail('help').output.contains("execution.environment value 'TOKEN' must not be null")
    }

    def "shows the output of a command that timed out"() {
        given:
        configure '''
            execution { commandTimeoutSeconds = 1; failurePolicy = 'FAIL_FAST' }
            commands { command 'echo waiting for lock; echo held by 123 >&2; sleep 60' }
        '''

        when:
        def lines = build.fail('multiRepoCommand').output.readLines()

        then:
        lines.count { it == 'waiting for lock' } == 1
        lines.count { it == 'held by 123' } == 1
    }

    def "raw Git commands accept quotes inside an argument"() {
        given:
        gitRepositories()
        configure '''
            gitCommands { command 'log -1 --format="subject is %s"' }
        '''

        when:
        def result = build.run('multiRepoGitCommand')

        then:
        result.output.readLines().count { it == 'subject is Initial' } == 2
    }

    def "finds tasks by path, from rules and in included builds, and ignores broken tasks nobody asked for"() {
        given:
        def record = { name -> "tasks.register('$name') { doLast { new File(rootDir, '${name}.txt').text = path } }\n" }
        build.file('core/settings.gradle', "rootProject.name = 'core'\ninclude 'sub'\nincludeBuild 'inc'")
        build.file('core/build.gradle', "plugins { id 'java' }\n" + record('top'))
        build.file('core/sub/build.gradle', record('nested') + "tasks.register('deploy') { throw new GradleException('no credentials') }")
        build.file('core/inc/settings.gradle', "rootProject.name = 'inc'")
        build.file('core/inc/build.gradle', record('included'))
        build.file('core/build/test-results/test/old.xml', '')
        build.file('api/settings.gradle', "rootProject.name = 'api'")
        build.file('api/build.gradle', record('top') + record('topmost'))
        configure """
            execution { $REAL_GRADLE }
            gradle { tasks = ['top', 'cleanTest', 'sub:nested', ':nested', ':inc:included', 'topm'] }
        """

        when:
        def result = build.run('multiRepoGradle')

        then:
        build.read('core/top.txt') == ':top'
        build.read('core/nested.txt') == ':sub:nested'
        Files.exists(build.path('core/inc/included.txt'))
        !Files.exists(build.path('core/build/test-results/test/old.xml'))
        result.output.contains("SKIPPED core: Gradle task ':nested' was not found")

        and: 'an abbreviation never selects another task'
        build.read('api/top.txt') == ':top'
        !Files.exists(build.path('api/topmost.txt'))
        result.output.contains("SKIPPED api: Gradle task 'topm' was not found")
        hasSummary(result, 2, 0, 7, 0)
    }

    def "passes Gradle arguments through, also to the check for tasks that depend on them"() {
        given:
        ['core', 'api'].each {
            build.file("$it/settings.gradle", "rootProject.name = '$it'")
            build.file("$it/build.gradle", '''
                tasks.register('unwanted') { doLast { file('unwanted.txt').text = '' } }
                if (providers.gradleProperty('who').present) {
                    tasks.register('greet') {
                        dependsOn 'unwanted'
                        doLast { file('greet.txt').text = who }
                    }
                }
            ''')
        }
        configure """
            execution { $REAL_GRADLE }
            gradle {
                arguments = ['-x', 'unwanted', '-Pwho=you and me']
                tasks = ['greet']
            }
        """

        when:
        build.run('multiRepoGradle')

        then:
        ['core', 'api'].every { build.read("$it/greet.txt") == 'you and me' }
        ['core', 'api'].every { !Files.exists(build.path("$it/unwanted.txt")) }
    }

    def "rejects Gradle options in tasks, and arguments without tasks"() {
        when:
        configure "gradle { tasks = ['build', '-x', 'test'] }"

        then:
        build.fail('help').output.contains("'-x' is an option, not a Gradle task. Use arguments = [...] for options.")

        when:
        configure "gradle { arguments = ['--offline'] }"

        then:
        build.fail('help').output.contains('gradle.arguments needs tasks in the same gradle block')
    }

    def "Git operations never reach the repository around a directory that is not one"() {
        given: 'a consumer build that is a repository with uncommitted work, and empty directories in it'
        build.file('notes.txt', 'committed')
        configure """
            git { reset { mode = '--hard' } }
            gitCommands { command 'reset --hard' }
        """
        build.gitRepository('Initial')
        build.file('notes.txt', 'uncommitted work')

        when:
        def structured = build.fail('multiRepoGit')
        def raw = build.fail('multiRepoGitCommand')

        then:
        build.read('notes.txt') == 'uncommitted work'
        [structured, raw].every { it.output.contains('not a git repository') }
        hasSummary(structured, 0, 2, 0, 0)
        hasSummary(raw, 0, 2, 0, 0)
    }

    def "checkout never treats the branch as a path"() {
        given:
        gitRepositories()
        build.file('core/tracked.txt', 'uncommitted work')
        configure "git { checkout { branch = 'tracked.txt' } }"

        when:
        def result = build.fail('multiRepoGit')

        then:
        build.read('core/tracked.txt') == 'uncommitted work'
        hasSummary(result, 0, 2, 0, 0)
    }

    def "checkout creates a local branch for a branch that only the remote has"() {
        given:
        gitRepositories()
        build.git('-C', 'core', 'branch', 'shared')
                .git('-C', 'api', 'remote', 'add', 'origin', '../core')
                .git('-C', 'api', 'fetch', '-q', 'origin')
        configure "git { checkout { branch = 'shared' } }"

        when:
        build.run('multiRepoGit')

        then:
        ['core', 'api'].every { build.read("$it/.git/HEAD").trim() == 'ref: refs/heads/shared' }
    }

    def "tells the user when a failure leaves changes in the stash"() {
        given:
        gitRepositories()
        build.file('core/tracked.txt', 'work')
        configure "git { stash(); checkout { branch = 'absent' }; stashPop() }"

        when:
        def result = build.fail('multiRepoGit')

        then:
        result.output.readLines().count { it.contains('changes saved by stash() are still in the stash') } == 1
        result.output.contains('core: changes saved by stash()')
    }

    def "looks for tasks in the project that the Gradle arguments select"() {
        given:
        ['core', 'api'].each {
            build.file("$it/settings.gradle", "rootProject.name = '$it'\ninclude 'sub'")
            build.file("$it/build.gradle", "tasks.register('top')")
            build.file("$it/sub/build.gradle", "tasks.register('inner') { doLast { file('inner.txt').text = '' } }")
        }
        configure """
            execution { $REAL_GRADLE }
            gradle { tasks = ['top', 'inner']; arguments = ['-p', 'sub'] }
        """

        when:
        def result = build.run('multiRepoGradle')

        then:
        Files.exists(build.path('core/sub/inner.txt'))
        result.output.contains("SKIPPED core: Gradle task 'top' was not found")
        hasSummary(result, 2, 0, 2, 0)
    }

    def "the check for tasks uses the dependency verification mode of the arguments"() {
        given:
        build.mavenModule('demo:unlisted:1')
        ['core', 'api'].each {
            build.file("$it/settings.gradle", "rootProject.name = '$it'")
            build.file("$it/gradle/verification-metadata.xml", """<?xml version="1.0" encoding="UTF-8"?>
<verification-metadata xmlns="https://schema.gradle.org/dependency-verification">
   <configuration><verify-metadata>true</verify-metadata><verify-signatures>false</verify-signatures></configuration>
   <components/>
</verification-metadata>
""")
            build.file("$it/build.gradle", """
                buildscript {
                    repositories { maven { url = uri('../repo') } }
                    dependencies { classpath 'demo:unlisted:1' }
                }
                tasks.register('top')
            """)
        }
        configure """
            execution { $REAL_GRADLE }
            gradle { tasks = ['top']; arguments = ['--dependency-verification', 'off'] }
        """

        expect:
        hasSummary(build.run('multiRepoGradle'), 2, 0, 0, 0)
    }

    def "skips tasks that an included build does not have"() {
        given:
        def record = { name -> "tasks.register('$name') { doLast { file('${name}.txt').text = '' } }\n" }
        build.file('core/settings.gradle', "rootProject.name = 'core'\nincludeBuild 'inc'")
        build.file('core/build.gradle', '')
        build.file('core/inc/settings.gradle', "rootProject.name = 'inc'\ninclude 'sub'\nincludeBuild 'nested'")
        build.file('core/inc/build.gradle', record('present'))
        build.file('core/inc/sub/build.gradle', record('deep'))
        build.file('core/inc/nested/settings.gradle', "rootProject.name = 'nested'")
        build.file('core/inc/nested/build.gradle', record('nest'))
        build.file('api/settings.gradle', "rootProject.name = 'api'")
        build.file('api/build.gradle', '')
        configure """
            execution { failurePolicy = 'FAIL_FAST'; $REAL_GRADLE }
            gradle { tasks = [':inc:present', 'inc:sub:deep', ':inc:nested:nest', ':inc:absent', ':inc:sub:absent', ':inc:nested:absent', ':inc:none:absent'] }
        """

        when:
        def result = build.run('multiRepoGradle')

        then:
        ['present', 'sub/deep', 'nested/nest'].every { Files.exists(build.path("core/inc/${it}.txt")) }
        [':inc:absent', ':inc:sub:absent', ':inc:nested:absent', ':inc:none:absent'].every {
            result.output.contains("SKIPPED core: Gradle task '$it' was not found")
        }
        hasSummary(result, 1, 0, 11, 0)
    }

    def "an included build that cannot be configured fails and is not skipped"() {
        given:
        ['core', 'api'].each {
            build.file("$it/settings.gradle", "rootProject.name = '$it'\nincludeBuild 'inc'")
            build.file("$it/build.gradle", '')
            build.file("$it/inc/settings.gradle", "rootProject.name = 'inc'")
            build.file("$it/inc/build.gradle", "throw new GradleException('broken build')")
        }
        configure """
            execution { $REAL_GRADLE }
            gradle { tasks = [':inc:any'] }
        """

        when:
        def result = build.fail('multiRepoGradle')

        then:
        result.output.contains('broken build')
        hasSummary(result, 0, 2, 0, 0)
    }

    def "Gradle arguments may choose the console: #arguments"() {
        given:
        ['core', 'api'].each {
            build.file("$it/settings.gradle", "rootProject.name = '$it'")
            build.file("$it/build.gradle", "tasks.register('top')")
        }
        configure """
            execution { $REAL_GRADLE }
            gradle { tasks = ['top']; arguments = $arguments }
        """

        expect:
        hasSummary(build.run('multiRepoGradle'), 2, 0, 0, 0)

        where:
        arguments << ["['--console=verbose']", "['--console', 'verbose']"]
    }

    def "secrets in command lines are not logged"() {
        given:
        ['core', 'api'].each {
            build.file("$it/settings.gradle", "rootProject.name = '$it'")
            build.file("$it/build.gradle", "tasks.register('top') { doLast { file('got.txt').text = password } }")
        }
        gitRepositories()
        configure """
            execution { commandTimeoutSeconds = 60; $REAL_GRADLE }
            gradle { tasks = ['top']; arguments = ['-Ppassword=s3cret value'] }
            gitCommands { command 'remote add origin https://me:s3cret@example.com/x.git' }
            commands { command 'true -Ppassword=s3cret' }
        """

        when:
        def result = build.run('multiRepoRun')

        then:
        build.read('core/got.txt') == 's3cret value'
        build.read('core/.git/config').contains('me:s3cret@example.com')
        !result.output.contains('s3cret')

        when:
        configure "execution { commandTimeoutSeconds = 1 }; commands { command 'sleep 60; true -Ppassword=s3cret' }"
        result = build.fail('multiRepoCommand')

        then:
        result.output.contains('TIMED OUT core')
        !result.output.contains('s3cret')
    }

    def "a Git command that times out does not leave the repository locked"() {
        given:
        gitRepositories()
        ['core', 'api'].each {
            build.file("$it/.gitattributes", 'slow.txt filter=slow')
            build.git('-C', it, 'config', 'filter.slow.clean', 'touch ../started.txt; sleep 60; cat')
            build.file("$it/slow.txt", 'slow')
        }
        configure """
            execution { commandTimeoutSeconds = 2 }
            gitCommands { command 'add slow.txt' }
        """

        when:
        def result = build.fail('multiRepoGitCommand')

        then:
        hasSummary(result, 0, 2, 0, 2)
        Files.exists(build.path('started.txt'))
        ['core', 'api'].every { !Files.exists(build.path("$it/.git/index.lock")) }
    }

    def "commit is skipped where there is nothing to commit, and later operations still run"() {
        given:
        gitRepositories()
        build.file('api/tracked.txt', 'changed')
        configure """
            execution { failurePolicy = 'FAIL_FAST' }
            git { commit { all = true; message = 'Bump' }; currentBranch() }
        """

        when:
        def result = build.run('multiRepoGit')

        then:
        result.output.contains('SKIPPED core: there is nothing to commit')
        build.read('core/.git/logs/HEAD').readLines().size() == 1
        build.read('api/.git/logs/HEAD').trim().endsWith('commit: Bump')
        hasSummary(result, 3, 0, 1, 0)
    }

    def "a commit that a hook rejects fails and is not skipped"() {
        given:
        gitRepositories()
        ['core', 'api'].each {
            build.file("$it/tracked.txt", 'changed')
            build.file("$it/.git/hooks/pre-commit", '#!/bin/sh\necho rejected >&2\nexit 1\n')
            build.path("$it/.git/hooks/pre-commit").toFile().setExecutable(true)
        }
        configure "git { commit { all = true; message = 'Bump' } }"

        when:
        def result = build.fail('multiRepoGit')

        then:
        result.output.contains('rejected')
        hasSummary(result, 0, 2, 0, 0)
    }

    def "Git operations never reach a surrounding repository, also with a colon in the path"() {
        given:
        build.file('notes.txt', 'committed')
        ['a:b/plain', 'a:b/own'].each { Files.createDirectories(build.path(it)) }
        build.apply('multi-repo', """
            multiRepo {
                repositories { repository('plain', 'a:b/plain'); repository('own', 'a:b/own') }
                git { reset { mode = '--hard' } }
                gitCommands { command 'reset --hard' }
            }
        """)
        build.gitRepository('Initial')
        gitRepositories()
        build.git('init', '-q', 'a:b/own')
        build.file('a:b/own/own.txt', 'original')
        build.git('-C', 'a:b/own', 'add', '-A').git('-C', 'a:b/own', 'commit', '-q', '-m', 'Initial')
        build.file('a:b/own/own.txt', 'changed')
        build.file('notes.txt', 'uncommitted work')

        when:
        def structured = build.fail('multiRepoGit')
        def raw = build.fail('multiRepoGitCommand')

        then:
        build.read('notes.txt') == 'uncommitted work'
        build.read('a:b/own/own.txt') == 'original'
        [structured, raw].every { it.output.contains('is not a git repository itself, but lies inside one') }
        hasSummary(structured, 1, 1, 0, 0)
        hasSummary(raw, 1, 1, 0, 0)
    }

    def "leaves out exclusions of tasks that a repository does not have"() {
        given:
        ['core', 'api'].each { build.file("$it/settings.gradle", "rootProject.name = '$it'") }
        build.file('core/build.gradle', """
            tasks.register('checkAll') { doLast { file('checked.txt').text = '' } }
            tasks.register('top') { dependsOn 'checkAll'; doLast { file('top.txt').text = '' } }
        """)
        build.file('api/build.gradle', "tasks.register('top') { doLast { file('top.txt').text = '' } }")
        configure """
            execution { failurePolicy = 'FAIL_FAST'; $REAL_GRADLE }
            gradle { tasks = ['top']; arguments = $arguments }
        """

        when:
        def result = build.run('multiRepoGradle')

        then: 'an abbreviated exclusion still works'
        ['core', 'api'].every { Files.exists(build.path("$it/top.txt")) }
        !Files.exists(build.path('core/checked.txt'))
        !result.output.contains("core: Gradle task '")
        result.output.contains("[multi-repo] api: Gradle task '$name' to exclude was not found")
        hasSummary(result, 2, 0, 0, 0)

        where:
        name        | arguments
        'checkAll'  | "['-x', 'checkAll']"
        ':checkAll' | "['--exclude-task=:checkAll']"
        'cA'        | "['-xcA', '--offline']"
    }

    def "options of a missing task do not reach another task"() {
        given:
        ['core', 'api'].each { build.file("$it/settings.gradle", "rootProject.name = '$it'") }
        def record = "doLast { file('ran.txt') << name + project.findProperty('p') + ' ' }"
        build.file('core/build.gradle', "tasks.register('first') { $record }")
        build.file('api/build.gradle', """
            abstract class Named extends DefaultTask {
                @Input @Optional @org.gradle.api.tasks.options.Option(option = 'label', description = 'Label')
                abstract Property<String> getLabel()
                @TaskAction void run() { new File(project.projectDir, 'ran.txt') << name + label.get() + ' ' }
            }
            tasks.register('first') { $record }
            tasks.register('second', Named)
        """)
        configure """
            execution { $REAL_GRADLE }
            gradle { tasks = ['first', 'second']; arguments = ['--label', 'x', '--max-workers', '2', '-Pp=1'] }
        """

        when:
        def result = build.run('multiRepoGradle')

        then:
        build.read('core/ran.txt') == 'first1 '
        build.read('api/ran.txt') == 'first1 secondx '
        result.output.contains("core: option --label was left out, because its Gradle task 'second' was not found")
        !result.output.contains('api: option')
        hasSummary(result, 2, 0, 1, 0)
    }
}
