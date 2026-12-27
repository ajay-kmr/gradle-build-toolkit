package dev.gradle.toolkit.multirepo

import spock.lang.IgnoreIf

import java.nio.file.Files

@IgnoreIf({ os.windows })
class WorkspaceBuildSpec extends WorkspaceSpecification {
    private static final List<String> BUILD = ['toolkit build', 'bom build', 'core build', 'app build', 'tool check', 'scripts', 'checks test']

    def 'buildAll goes through all repositories in order'() {
        when:
        def result = run('buildAll', '--jobs=1', '-Pspecial=a b', '--gradle-args=--info')

        then:
        called() == BUILD
        calls.text.contains('toolkit build publish -PtoolkitPublishUrl=file:' + workspace.path.replace(' ', '%20') + '/.repository')
        calls.text.contains("checks test -PworkspaceDir=$workspace")
        calls.text.contains("scripts $workspace/.repository extra")
        calls.text.contains('core build publish -Pspecial=a b --info')
        !calls.text.contains('testMaxParallelForks')
        row(result, 'scripts', 'build', '5', '3', '0', '2')
        result.output.contains('TOTAL (7 steps)')
        result.output.contains('Code quality')

        when: 'the same command with another property'
        run('buildAll', '--jobs=1', '-Pspecial=c')

        then:
        calls.text.contains('core build publish -Pspecial=c')
    }

    def 'nothing runs after a failure'() {
        when:
        def result = fail('buildAll', '--jobs=1', FAIL_IN: 'core')

        then:
        called() == ['toolkit build', 'bom build', 'core build']
        row(result, 'core', 'build', '0', '0', '0', '0', '0s', 'FAILED (before the tests ran)')
        result.output.contains('Failed: core. The steps after it were not run.')
    }

    def 'a failed build tool ends the run'() {
        when:
        fail('testAll', FAIL_IN: 'toolkit')

        then:
        called() == ['toolkit publish']
    }

    def 'counts tests once, and the findings of the last build'() {
        given:
        ['test', 'fastTest'].each {
            file("core/build/test-results/$it/TEST-a.xml", '<testsuite name="a" tests="4" skipped="1" failures="0" errors="1">\n<testsuite tests="9">')
        }
        file('core/build/reports/checkstyle/main.xml', '<error a/><error b/>')
        file('core/build/reports/spotbugs/main.html', '<td>Total Warnings</td>\n<td><b>7</b></td>')
        file('core/build/reports/jacoco/test/jacocoTestReport.xml',
                '<counter type="LINE" missed="9" covered="1"/><counter type="LINE" missed="1" covered="3"/>')

        when:
        def result = run('buildAll', '--only=core')

        then:
        called() == ['toolkit publish', 'core build']
        row(result, 'core', 'build', '4', '2', '1', '1', '0s', 'OK')
        row(result, 'core', 'build', '2', '-', '7', '75.0%')
    }

    def 'repositories that do not need each other run at the same time'() {
        given:
        ['left', 'right', 'top'].each { wrapper(new File(workspace, it)) }
        uses('left', 'core')
        uses('right', 'core')
        uses('top', 'left')
        uses('app', 'top', 'right')
        list('bom bom', 'core library', 'left library', 'right library', 'top library', 'app service', 'checks checks')

        when:
        def result = run('buildAll', WORKSPACE_JOBS: '2', MEET: 'left right')

        then:
        [['core', 'left'], ['core', 'right'], ['left', 'top'], ['top', 'app'], ['right', 'app'], ['app', 'checks']].every { first, second ->
            ended().indexOf(first) < ended().indexOf(second)
        }
        result.output.contains('TOTAL (8 steps)')
        result.output.contains('output of left')
        calls.readLines().any { it.startsWith('left build publish -PtestMaxParallelForks=') }
        !calls.readLines().any { it.startsWith('app build publish -PtestMaxParallelForks=') }

        when: 'one is needed only through a repository that is not selected'
        run('buildAll', '--only=core,top', '--jobs=2', SLOW_IN: 'core')

        then:
        ended().indexOf('core') < ended().indexOf('top')

        when: 'a number of test JVMs is set'
        run('testAll', '--jobs=2', '--test-forks=3')

        then:
        calls.readLines().findAll { it.contains('testMaxParallelForks') }.every { it.contains('=3') && it.count('testMaxParallelForks') == 1 }

        when: 'one fails while the other runs'
        result = fail('buildAll', '--jobs=2', MEET: 'left right', FAIL_IN: 'left', SLOW_IN: 'right')

        then:
        'right' in ended()
        !called().contains('app build')
        result.output.contains('Failed: left.')
    }

    def 'installAll publishes without tests, in the listed order'() {
        when:
        run('installAll')

        then:
        called() == ['toolkit publish', 'bom assemble', 'core assemble', 'app assemble']
    }

    def 'testAll verifies the BOM and publishes'() {
        when:
        run('testAll', '--jobs=1', '--fresh')

        then:
        called() == ['toolkit publish', 'bom check', 'core test', 'app test', 'tool check', 'scripts', 'checks test']
        calls.text.contains('core test publish --no-build-cache --rerun-tasks')
    }

    def 'checkAll publishes the service and runs only the checks'() {
        when:
        run('checkAll', '--jobs=1')

        then:
        called() == ['toolkit publish', 'app publish', 'tool check', 'scripts', 'checks test']
    }

    def 'runApp publishes what is missing and starts the service'() {
        when:
        run('runApp', '--jobs=1', '--args=--server.port=9090')

        then:
        called() == ['toolkit publish', 'bom assemble', 'core assemble', 'app quarkusDev']
        calls.text.contains('app quarkusDev --args=--server.port=9090')

        when:
        file('.repository/org/acme/tools/core/1/core-1.jar', '')
        file('.repository/org/acme/tools/bom/1/bom-1.pom', '')
        run('runApp')

        then:
        called() == ['toolkit publish', 'app quarkusDev']
    }

    def 'cleanAll needs no order and deletes the local repository only on request'() {
        given:
        file('.repository/org/acme/toolkit/settings/1/settings-1.jar', '')

        when:
        run('cleanAll', '--jobs=4', MEET: 'bom core app checks')

        then:
        called().toSet() == ['bom clean', 'core clean', 'app clean', 'checks clean'].toSet()
        new File(workspace, '.repository').exists()

        when:
        run('cleanAll', '--local-repository')

        then:
        !new File(workspace, '.repository').exists()
    }

    def 'refuses the local repository #name'() {
        given:
        configure("localRepository = '$name'")

        expect:
        fail('cleanAll', '--local-repository').output.contains('workspace.localRepository must be')
        new File(workspace, 'core').exists()

        where:
        name << ['', '.', '..', '/tmp', '../toolkit', 'core', '.GIT', '.repository/x']
    }

    def 'refuses a local repository that is a link'() {
        given:
        Files.createSymbolicLink(workspace.toPath().resolve('.repository'), workspace.toPath().resolve('core'))

        expect:
        fail('cleanAll', '--local-repository').output.contains('must not be a symbolic link')
        new File(workspace, 'core/gradlew').exists()
    }

    def 'an option wins over the environment, and that over the kept settings'() {
        given: 'nothing is published yet, so that comes first'
        build.file('workspace.local.conf', '# mine\nWORKSPACE_ONLY=bom\nJAVA_HOME=/kept/java\nOTHER=x\n')

        when:
        def result = run('testAll', JAVA_HOME: '')

        then:
        called() == ['toolkit publish', 'bom assemble', 'core assemble', 'bom check']
        result.output.contains("unknown setting 'OTHER' is ignored")
        result.output.contains('output of bom, JAVA_HOME=/kept/java')

        when:
        run('testAll', '--jobs=1', ACME_ONLY: 'core')

        then:
        called() == ['toolkit publish', 'bom assemble', 'core assemble', 'core test']

        when:
        run('installAll', '--only=app', WORKSPACE_ONLY: 'core')

        then:
        called() == ['toolkit publish', 'app assemble']
    }

    def 'rejects wrong settings: #message'() {
        when:
        if (repositories) list(repositories)

        then:
        fail(arguments as String[]).output.contains(message)

        where:
        arguments                     | repositories   || message
        ['buildAll', '--jobs=0']      | null           || 'WORKSPACE_JOBS must be a number'
        ['buildAll', '--only=nosuch'] | null           || 'WORKSPACE_ONLY: not in'
        ['buildAll']                  | 'core thing'   || "the type of 'core' must be one of"
        ['buildAll']                  | '../x library' || 'is not the name of a directory'
        ['buildAll']                  | 'gone library' || 'gone: directory not found'
        ['runApp']                    | 'core library' || 'lists no service to run'
    }

    def 'showConfig says where a setting is from'() {
        when:
        def result = run('showConfig', '--jobs=2', WORKSPACE_ONLY: 'core')

        then:
        result.output =~ /WORKSPACE_ONLY +core \(from environment\)/
        result.output =~ /WORKSPACE_JOBS +2 \(from option\)/
        called() == []
    }

    private void file(String path, String text) {
        File file = new File(workspace, path)
        file.parentFile.mkdirs()
        file.text = text
    }
}
