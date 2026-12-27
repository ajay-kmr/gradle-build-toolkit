package dev.gradle.toolkit.multirepo

import spock.lang.IgnoreIf

@IgnoreIf({ os.windows })
class WorkspaceCommandsSpec extends WorkspaceSpecification {
    /** A bare repository for core, and clones of it: core with a remote, and docs without one. */
    private void repositories() {
        list('core library', 'docs other', 'gone other')
        File core = new File(workspace, 'core')
        git(core, 'init', '-q', '-b', 'main')
        git(core, 'add', '-A')
        git(core, 'commit', '-q', '-m', 'Initial')
        git(directory.toFile(), 'clone', '-q', '--bare', core.path, 'remotes/core.git')
        git(core, 'remote', 'add', 'origin', "$directory/remotes/core.git")
        git(core, 'push', '-q', '-u', 'origin', 'main')
        git(new File(workspace, 'docs'), 'init', '-q', '-b', 'main')
    }

    private static String git(File folder, String... arguments) {
        folder.mkdirs()
        def process = new ProcessBuilder(['git', '-c', 'user.name=T', '-c', 'user.email=t@example.com', '-c', 'commit.gpgsign=false'] + (arguments as List))
                .directory(folder).redirectErrorStream(true).start()
        String output = process.inputStream.text
        assert process.waitFor() == 0: output
        output
    }

    def 'gitAll runs in every repository and names what it skips'() {
        given:
        repositories()

        when:
        def result = run('gitAll', '--args=pull')

        then:
        row(result, 'core', 'main', 'OK')
        row(result, 'docs', 'main', 'SKIPPED (no remote)')
        row(result, 'gone', '-', 'SKIPPED (not in the workspace: see cloneAll)')

        when: 'a new branch is pulled, then pushed'
        run('gitAll', '--args=switch -c "work/{name}"')
        def pulled = run('gitAll', '--args=git pull', '--only=core')
        def pushed = run('gitAll', '--args=push', '--only=core')

        then:
        row(pulled, 'core', 'work/core', 'SKIPPED (the branch has no upstream)')
        row(pushed, 'core', 'work/core', 'OK')
        git(new File("$directory/remotes/core.git"), 'branch').contains('work/core')
    }

    def 'a failure does not stop the others and fails the task'() {
        given:
        repositories()

        when:
        def result = fail('gitAll', '--args=rev-parse HEAD')

        then:
        row(result, 'core', 'main', 'OK')
        row(result, 'docs', 'main', 'FAILED')
        result.output.contains('Failed in 1 of 3 repositories')
        fail('gitAll').output.contains('gitAll needs a Git command')
    }

    def 'the Git tasks take a change from a new branch to the remote'() {
        given:
        repositories()
        list('core library', 'docs other')
        File core = new File(workspace, 'core')
        File remote = new File("$directory/remotes/core.git")
        git(new File(workspace, 'docs'), 'commit', '-q', '--allow-empty', '-m', 'Initial')

        when:
        def created = run('branchAll', '--branch=feature/x')
        def switched = run('switchAll', '--branch=feature/x')
        new File(core, 'new.txt').text = 'new'
        def unstaged = run('commitAll', '--message=Too early')
        run('addAll')
        def committed = run('commitAll', '--message=It\'s "new" in {name}')
        def pushed = run('pushAll', '--branch=feature/x')
        def back = run('checkoutAll', '--branch=main')
        def pulled = run('pullAll', '--branch=feature/x')

        then:
        row(created, 'core', 'main', 'OK')
        row(switched, 'docs', 'feature/x', 'OK')
        row(unstaged, 'core', 'feature/x', 'SKIPPED (nothing staged to commit)')
        row(committed, 'core', 'feature/x', 'OK')
        row(committed, 'docs', 'feature/x', 'SKIPPED (nothing staged to commit)')
        row(pushed, 'core', 'feature/x', 'OK')
        row(pushed, 'docs', 'feature/x', 'SKIPPED (no remote)')
        git(remote, 'log', '-1', '--format=%s', 'feature/x').trim() == 'It\'s "new" in core'
        row(back, 'core', 'main', 'OK')
        row(pulled, 'core', 'main', 'OK')
        new File(core, 'new.txt').exists()
    }

    def 'pullAll and pushAll use the current branch by default'() {
        given:
        repositories()

        expect:
        row(run('pullAll', '--only=core'), 'core', 'main', 'OK')
        row(run('pushAll', '--only=core'), 'core', 'main', 'OK')
    }

    def 'the Git tasks name what is missing'() {
        expect:
        fail('switchAll').output.contains('switchAll needs a branch')
        fail('branchAll', '--branch=-D').output.contains('Not the name of a branch: -D')
        fail('commitAll').output.contains('commitAll needs a message')
    }

    def 'the help of a task has its options and examples, and the list of tasks has one line for it'() {
        when:
        def help = run('-q', 'help', '--task', 'gitAll').output
        def tasks = run('-q', 'tasks', '--group', 'workspace').output

        then:
        help.contains('--only     The repositories to use')
        help.contains('./gradlew gitAll --args="status -sb"')
        tasks.contains('gitAll - Runs a Git command in every repository')
        !tasks.contains('Examples:')
    }

    def 'every workspace task has examples'() {
        given:
        def listed = run('-q', 'tasks', '--group', 'workspace').output.readLines().findAll { it =~ /^\w+ - / }*.replaceAll(' - .*', '')

        expect:
        listed as Set == dev.gradle.toolkit.multirepo.workspace.TaskHelp.EXAMPLES.keySet()
    }

    def 'the start script shows the help of a task'() {
        given: 'a stand-in for Java that prints its arguments'
        run('wrapper')
        run('wrapper', '--rerun')
        File project = new File(workspace, 'dev')
        File java = new File(directory.toFile(), 'jdk/bin/java')
        java.parentFile.mkdirs()
        java.text = '#!/bin/sh\nprintf "<%s>" "$@"\n'
        java.executable = true
        def start = { String... arguments ->
            def builder = new ProcessBuilder(['sh', new File(project, 'gradlew').path] + (arguments as List)).redirectErrorStream(true)
            builder.environment().JAVA_HOME = java.parentFile.parent
            builder.start().inputStream.text.replaceAll('.*gradle-wrapper.jar>', '')
        }
        String windows = new File(project, 'gradlew.bat').text

        expect:
        start('gitAll', '--help') == '<-q><help><--task><gitAll>'
        start('gitAll', '--only=core', '--help') == '<-q><help><--task><gitAll>'
        start('--help') == '<--help>'
        start('gitAll', '--args=commit -m "a  b"') == '<gitAll><--args=commit -m "a  b">'
        start() == ''
        windows.count('-q help --task "%~1" & call :exitWithErrorLevel') == 1
        windows.count(':withoutTaskHelp') == 1
    }

    def 'execAll gives the name to a line of shell'() {
        given:
        list('core library', 'docs other', 'gone other')

        when:
        def result = run('execAll', '--command=echo "<$WORKSPACE_NAME {name}>" | tr a-z A-Z')

        then:
        result.output.contains('<DOCS DOCS>')
        row(result, 'gone', '-', 'SKIPPED')
    }

    def 'cloneAll clones what is missing from beside the origin of this project'() {
        given:
        repositories()
        list('core library', 'docs other', 'gone other')
        git(directory.toFile(), 'clone', '-q', '--bare', "$workspace/core", 'remotes/gone.git')
        git(new File(workspace, 'dev'), 'init', '-q')
        git(new File(workspace, 'dev'), 'remote', 'add', 'origin', "$directory/remotes/dev.git")

        when:
        def result = run('cloneAll')

        then:
        row(result, 'core', 'main', 'SKIPPED (already in the workspace)')
        row(result, 'gone', 'main', 'OK')
        new File(workspace, 'gone/gradlew').exists()

        when: 'one cannot be cloned'
        list('core library', 'nosuch other', 'app service')
        result = fail('cloneAll', "--url=$directory/remotes/")

        then:
        row(result, 'nosuch', '-', 'FAILED')
        row(result, 'app', '-', 'FAILED (the directory exists and is not a Git repository)')
    }

    def 'statusAll shows each repository'() {
        given:
        repositories()
        new File(workspace, 'core/gradle.properties').text = 'version=1.2'
        new File(workspace, 'core/gradle/wrapper/gradle-wrapper.properties').text = 'distributionUrl=https\\://x/gradle-9.9.4-bin.zip'

        when:
        def result = run('statusAll')

        then:
        row(result, 'core', 'library', 'main', '2 changed', '1.2', '9.9.4', 'no')
        row(result, 'gone', 'not a Git repository or missing')
        result.output.contains('(published: no)')
    }

    def 'the repositories of the workspace can be used in a plan'() {
        given:
        list('core library', 'docs other')
        build.file('build.gradle', build.path('build.gradle').toFile().text.replace('multiRepo {',
                "multiRepo {\n plans { plan('names') { repositories = ['docs']; commands { command 'pwd' } } }\n"))

        expect:
        run('multiRepoPlanNames').output.contains('Successful: 1 | Failed: 0')
    }
}
