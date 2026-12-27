package dev.gradle.toolkit.multirepo.workspace

/** The examples in the help of the workspace tasks, and "gradlew <task> --help" to show it. */
class TaskHelp {
    static final Map<String, List<String>> EXAMPLES = [
            buildAll   : ['', '--only=core,docs --jobs=2', '--fresh --gradle-args="--info"'],
            installAll : ['', '--only=core'],
            testAll    : ['', '--only=core --test-forks=2'],
            checkAll   : [''],
            showConfig : [''],
            cleanAll   : ['', '--only=core', '--local-repository'],
            runApp     : ['', '--args="--server.port=9090"'],
            statusAll  : ['', '--only=core,docs'],
            gitAll     : ['--args="status -sb"', '--args="pull --ff-only"', '--args="switch -c feature/x" --only=core,docs',
                          '--args="commit -m \'Describe the change\'"', '--args="tag {name}-1.0"'],
            pullAll    : ['', '--branch=main', '--branch=main --only=core,docs'],
            pushAll    : ['', '--branch=feature/x --only=core,docs'],
            switchAll  : ['--branch=main', '--branch=feature/x --only=core,docs'],
            checkoutAll: ['--branch=main', '--branch=feature/x --only=core,docs'],
            branchAll  : ['--branch=feature/x', '--branch=feature/x --only=core,docs'],
            addAll     : ['', '--only=core,docs'],
            commitAll  : ['--message="Describe the change"', '--message="Describe the change" --only=core,docs'],
            execAll    : ['--command="git log -1 --oneline"', '--command="echo {name}" --only=core,docs'],
            cloneAll   : ['', '--url=git@github.com:<owner>', '--args="--depth 1" --only=core,docs']].asImmutable()

    static String withExamples(String description, String task) {
        ([description, '', 'Examples:'] + EXAMPLES[task].collect { "  ./gradlew $task $it".toString().stripTrailing() }).join('\n')
    }

    private static final String UNIX_END = 'exec "$JAVACMD" "$@"'
    private static final String UNIX_START = '# Collect all arguments for the java command:'
    private static final String UNIX_HELP = '''\
# gradlew <task> --help shows the help of the task. Gradle itself would show its own options. Added by the multi-repo plugin.
case ${1-} in
  '' | -* ) ;;
  * )
    for arg do
        if [ "$arg" = --help ] ; then
            set -- -q help --task "$1"
            break
        fi
    done ;;
esac

'''
    private static final String WINDOWS_START = '@rem Execute gradlew'
    private static final String WINDOWS_ARGUMENTS = ' %* & call '

    /** Changes the start script that the task wrapper has written. Returns false if it does not look as expected. */
    static boolean addToUnixScript(File script) {
        String text = script.getText('UTF-8')
        if (text.contains(UNIX_HELP)) return true
        if (text.count(UNIX_START) != 1 || !text.contains(UNIX_END)) return false
        script.setText(text.replace(UNIX_START, UNIX_HELP + UNIX_START), 'UTF-8')
        true
    }

    static boolean addToWindowsScript(File script) {
        String text = script.getText('UTF-8')
        if (text.contains(':withoutTaskHelp')) return true
        String newline = text.contains('\r\n') ? '\r\n' : '\n'
        String execute = text.readLines().find { it.startsWith('endlocal & ') && it.contains(WINDOWS_ARGUMENTS) }
        if (!execute || text.count(WINDOWS_START) != 1) return false
        List<String> help = [
                '@rem gradlew TASK --help shows the help of the task. Gradle itself would show its own options. Added by the multi-repo plugin.',
                'if not "%~2"=="--help" goto withoutTaskHelp',
                'set FIRST_ARG=%~1',
                'if "%FIRST_ARG:~0,1%"=="-" goto withoutTaskHelp',
                execute.replace(WINDOWS_ARGUMENTS, ' -q help --task "%~1" & call '),
                '', ':withoutTaskHelp', '']
        script.setText(text.replace(WINDOWS_START, help.join(newline) + WINDOWS_START), 'UTF-8')
        true
    }
}
