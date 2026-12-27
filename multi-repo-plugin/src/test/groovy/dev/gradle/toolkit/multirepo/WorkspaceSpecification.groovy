package dev.gradle.toolkit.multirepo

import dev.gradle.toolkit.testsupport.TestBuild
import org.gradle.testkit.runner.BuildResult
import spock.lang.Specification
import spock.lang.TempDir

import java.nio.file.Files
import java.nio.file.Path

/** A workspace with a space in its path. Stand-ins for the Gradle Wrapper write down how they are called. */
abstract class WorkspaceSpecification extends Specification {
    private static final String WRAPPER = '''#!/bin/sh
name=$(basename "$PWD")
echo "$name $*" | sed -e 's/--console=plain //' -e 's/ --stacktrace//' >> "$CALLS"
# Runs until those that are to run at the same time have started, at most 10 seconds
case " $MEET " in *" $name "*)
  for other in $MEET; do
    i=0
    while ! grep -q "^$other " "$CALLS"; do i=$((i + 1)); [ $i -lt 100 ] || exit 1; sleep 0.1; done
  done ;;
esac
[ "$name" != "$SLOW_IN" ] || sleep 1
echo "$name" >> "$CALLS.ended"
echo "output of $name, JAVA_HOME=$JAVA_HOME"
[ "$name" != "$FAIL_IN" ]
'''

    @TempDir
    Path directory

    TestBuild build
    File workspace
    File calls
    Map<String, String> environment

    def setup() {
        workspace = Files.createDirectories(directory.resolve('my workspace')).toFile()
        build = TestBuild.in(workspace.toPath().resolve('dev'))
        calls = directory.resolve('calls').toFile()
        environment = [CALLS: calls.path]
        wrapper(new File(directory.toFile(), 'toolkit'))
        ['bom', 'core', 'app', 'tool', 'checks'].each { wrapper(new File(workspace, it)) }
        uses('app', 'core')
        new File(workspace, 'docs').mkdirs()
        new File(workspace, 'scripts').mkdirs()
        new File(workspace, 'scripts/checks.sh').text =
                'echo "scripts $WORKSPACE_REPOSITORY $EXTRA" >> "$CALLS"\necho "Ran 5 tests in 0.1s"\necho "OK (skipped=2)"\n'
        list('# comment', 'bom bom', 'core library', 'app service', 'tool tool', 'scripts script', 'checks checks', 'docs other')
        configure()
    }

    protected void configure(String more = '') {
        build.apply('multi-repo', """
            multiRepo {
                workspace {
                    group = 'org.acme.tools'
                    runTask = 'quarkusDev'
                    scriptEnvironment = [EXTRA: 'extra']
                    formerSettingPrefix = 'ACME_'
                    buildTool {
                        directory = file('../../toolkit')
                        publishUrlProperty = 'toolkitPublishUrl'
                        publishedAs = 'org.acme.toolkit:settings'
                    }
                    $more
                }
            }
        """)
    }

    protected static void wrapper(File repository) {
        new File(repository, 'gradle/wrapper').mkdirs()
        ['build.gradle', 'settings.gradle', 'gradle/wrapper/gradle-wrapper.jar'].each { new File(repository, it).text = '' }
        File script = new File(repository, 'gradlew')
        script.text = WRAPPER
        script.executable = true
    }

    protected void uses(String name, String... needed) {
        new File(workspace, "$name/build.gradle").text = needed.collect { "implementation 'org.acme.tools:$it'" }.join('\n')
    }

    protected void list(String... lines) { build.file('repositories.conf', lines.join('\n')) }

    protected BuildResult run(Map<String, String> variables = [:], String... arguments) { execute(variables, true, arguments) }

    protected BuildResult fail(Map<String, String> variables = [:], String... arguments) { execute(variables, false, arguments) }

    private BuildResult execute(Map<String, String> variables, boolean succeeds, String... arguments) {
        calls.text = ''
        new File(calls.path + '.ended').text = ''
        // Nothing from the machine that runs the tests may reach them.
        Map<String, String> all = System.getenv().findAll { !it.key.startsWith('WORKSPACE_') && !it.key.startsWith('GIT_') } +
                [GIT_CONFIG_GLOBAL: '/dev/null', GIT_CONFIG_SYSTEM: '/dev/null',
                 GIT_AUTHOR_NAME: 'T', GIT_AUTHOR_EMAIL: 't@example.com', GIT_COMMITTER_NAME: 'T', GIT_COMMITTER_EMAIL: 't@example.com'] +
                environment + variables
        all.each { name, value -> build.env(name, value) }
        BuildResult result = succeeds ? build.run(arguments) : build.fail(arguments)
        variables.keySet().each { build.env(it, '') }
        result
    }

    /** The repository and the first task of each call. */
    protected List<String> called() { calls.readLines().collect { it.startsWith('scripts ') ? 'scripts' : it.split(' ').take(2).join(' ') } }

    protected List<String> ended() { new File(calls.path + '.ended').readLines() }

    /** Whether the table has a row with these cells. */
    protected static boolean row(BuildResult result, String... cells) {
        String pattern = cells.collect { java.util.regex.Pattern.quote(it) }.join('\\s+')
        assert result.output.readLines().any { it =~ "^$pattern" }
        true
    }
}
