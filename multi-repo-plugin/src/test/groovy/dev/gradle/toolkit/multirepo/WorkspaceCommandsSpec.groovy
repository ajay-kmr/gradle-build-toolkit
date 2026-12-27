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
