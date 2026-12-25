package dev.gradle.toolkit.multirepo.gradle

class GradleTaskExecutor {
    /** Options with a value that can change which tasks exist or whether the build can be configured. */
    private static final List<String> PROBE_OPTIONS = [
            '-P', '--project-prop', '-D', '--system-prop', '-I', '--init-script', '--include-build',
            '-p', '--project-dir', '-g', '--gradle-user-home', '-b', '--build-file', '-c', '--settings-file',
            '--project-cache-dir', '-F', '--dependency-verification', '-M', '--write-verification-metadata', '--update-locks']
    private static final List<String> PROBE_FLAGS = [
            '--offline', '-U', '--refresh-dependencies', '--refresh-keys', '--export-keys', '--write-locks']

    /** Long options of Gradle itself. Any other long option belongs to the last task before it. */
    private static final List<String> GRADLE_OPTIONS = [
            'build-cache', 'build-file', 'configuration-cache', 'configuration-cache-problems', 'configure-on-demand',
            'console', 'console-unicode', 'continue', 'continuous', 'daemon', 'debug', 'dependency-verification',
            'develocity-plugin-version', 'develocity-url', 'dry-run', 'exclude-task', 'export-keys', 'foreground',
            'full-stacktrace', 'gradle-user-home', 'help', 'include-build', 'info', 'init-script', 'isolated-projects',
            'max-workers', 'no-build-cache', 'no-configuration-cache', 'no-configure-on-demand', 'no-continue',
            'no-daemon', 'no-isolated-projects', 'no-parallel', 'no-problems-report', 'no-rebuild', 'no-scan',
            'no-watch-fs', 'non-interactive', 'offline', 'parallel', 'priority', 'problems-report', 'profile',
            'project-cache-dir', 'project-dir', 'project-prop', 'property-upgrade-report', 'quiet',
            'refresh-dependencies', 'refresh-keys', 'rerun-tasks', 'scan', 'settings-file', 'show-version', 'stacktrace',
            'status', 'stop', 'system-prop', 'task-graph', 'update-locks', 'version', 'warn', 'warning-mode', 'watch-fs',
            'write-locks', 'write-verification-metadata']

    /** Writes the requested tasks that exist. Names are looked up one by one, so unrelated tasks are not created. */
    private static final String PROBE_SCRIPT = '''
if (gradle.parent == null) {
    gradle.projectsEvaluated { g ->
        // Exclusions may be abbreviated. If the matcher is not available, every name counts as a match.
        def matching = { names, String pattern ->
            try {
                def matcher = Class.forName('org.gradle.util.internal.NameMatcher').getDeclaredConstructor().newInstance()
                def match = matcher.find(pattern, names)
                match != null ? [match] : matcher.matches.toList()
            } catch (Exception | LinkageError ignored) {
                names.toList()
            }
        }
        def hasTask = { p, String name, boolean abbreviated ->
            p.tasks.names.contains(name) || p.tasks.findByName(name) != null || (abbreviated && matching(p.tasks.names, name))
        }
        def projectsAt = { from, String path, boolean abbreviated ->
            path.split(':').findAll { it }.inject([from]) { found, name ->
                found.collectMany { p ->
                    def children = p.childProjects
                    if (children.containsKey(name)) return [children[name]]
                    abbreviated ? matching(children.keySet(), name).collect { children[it] } : []
                }
            }
        }
        def inIncludedBuild
        inIncludedBuild = { build, String path, boolean abbreviated ->
            def included = build.includedBuilds.find { path.startsWith(':' + it.name + ':') }
            if (included == null) return false
            def model
            try {
                // Gradle has no public way to look into an included build, which it configures only when needed.
                included.target.ensureProjectsConfigured()
                model = included.target.mutableModel
                model.rootProject
            } catch (Exception | LinkageError ignored) {
                // Unknown: let Gradle itself run the task or report what is wrong.
                return true
            }
            def rest = path.substring(included.name.length() + 1)
            def projects = projectsAt(model.rootProject, rest.substring(0, rest.lastIndexOf(':')), abbreviated)
            projects ? projects.any { hasTask(it, rest.substring(rest.lastIndexOf(':') + 1), abbreviated) } : inIncludedBuild(model, rest, abbreviated)
        }
        // Gradle looks for names and relative paths from the project that -p or the working directory selects.
        def currentDir = g.startParameter.currentDir.canonicalFile
        def start = g.rootProject.allprojects.find { it.projectDir.canonicalFile == currentDir } ?: g.rootProject
        def exists = { String request, boolean abbreviated ->
            if (!request.contains(':')) return start.allprojects.any { hasTask(it, request, abbreviated) }
            def projects = projectsAt(request.startsWith(':') ? g.rootProject : start, request.substring(0, request.lastIndexOf(':')), abbreviated)
            if (projects) return projects.any { hasTask(it, request.substring(request.lastIndexOf(':') + 1), abbreviated) }
            inIncludedBuild(g, request.startsWith(':') ? request : ':' + request, abbreviated)
        }
        // Each line is 'task' or 'exclude', a space and a name or path.
        def requests = new File(System.getProperty('multiRepo.requestFile')).readLines('UTF-8')
        def found = requests.findAll { exists(it.substring(it.indexOf(' ') + 1), it.startsWith('exclude ')) }
        new File(System.getProperty('multiRepo.probeFile')).setText(found.join('\\n'), 'UTF-8')
    }
}
'''

    final runner
    final String systemGradle

    GradleTaskExecutor(runner, String systemGradle) {
        this.runner = runner
        this.systemGradle = systemGradle
    }

    Map execute(File repository, Map operation) {
        List<String> requestedTasks = (operation.tasks ?: []).collect { it.toString() }
        List<String> arguments = (operation.arguments ?: []).collect { it.toString() }
        if (!requestedTasks) return [status: 'FAILED', message: 'Gradle operation has no task names']

        File wrapper = new File(repository, isWindows() ? 'gradlew.bat' : 'gradlew')
        String executable = wrapper.isFile() ? wrapper.absolutePath : systemGradle
        Map probe = probeTasks(repository, executable, requestedTasks, excludedTasks(arguments), arguments)
        if (probe.status != 'SUCCESS') return probe

        List<String> available = requestedTasks.findAll { it in probe.tasks }
        List<String> missing = requestedTasks - available
        if (!available) {
            return [status: 'SKIPPED', message: "None of the requested Gradle tasks were found: ${missing.join(', ')}", skippedTasks: missing]
        }

        List<String> warnings = []
        arguments = withoutMissingExclusions(arguments, probe.excluded as List<String>, warnings)
        // Options such as --tests would otherwise end up on the task before the missing one.
        if (requestedTasks.last() in missing) arguments = withoutTaskOptions(arguments, requestedTasks.last(), warnings)

        // Gradle rejects a second --console option.
        List<String> console = arguments.any { it == '--console' || it.startsWith('--console=') } ? [] : ['--console=plain']
        Map result = runner.run(repository, command(executable, console + ['--no-daemon'] + available + arguments))
        if (result.status != 'TIMED_OUT') result.message = "Gradle tasks ${available.join(', ')} ${result.status == 'SUCCESS' ? 'completed' : 'failed'}"
        result.skippedTasks = missing
        result.warnings = warnings
        result
    }

    private Map probeTasks(File repository, String executable, List<String> requestedTasks, List<String> excludedTasks,
                           List<String> arguments) {
        File probeFile = File.createTempFile('multi-repo-task-probe-', '.txt')
        probeFile.delete()
        File requestFile = File.createTempFile('multi-repo-task-request-', '.txt')
        File initScript = File.createTempFile('multi-repo-task-probe-', '.gradle')
        try {
            requestFile.setText((requestedTasks.collect { 'task ' + it } + excludedTasks.collect { 'exclude ' + it }).join('\n'), 'UTF-8')
            initScript.setText(PROBE_SCRIPT, 'UTF-8')
            // The check needs every project configured, and must not be skipped by a configuration cache hit.
            List<String> args = ['--console=plain', '--no-daemon'] + probeArguments(arguments) + [
                    '-Dorg.gradle.configureondemand=false', '-Dorg.gradle.configuration-cache=false',
                    '-Dorg.gradle.unsafe.isolated-projects=false',
                    "-DmultiRepo.requestFile=${requestFile.absolutePath}", "-DmultiRepo.probeFile=${probeFile.absolutePath}",
                    '-I', initScript.absolutePath, 'help']
            Map result = runner.run(repository, command(executable, args.collect { it.toString() }))
            if (result.status != 'SUCCESS') {
                return result + [message: "Gradle task pre-check failed in ${repository}; build configuration failed, so task availability is unknown. ${result.message}"]
            }
            if (!probeFile.isFile()) return [status: 'FAILED', message: "Gradle task pre-check did not produce task metadata in ${repository}"]
            List<String> found = probeFile.readLines('UTF-8')
            [status: 'SUCCESS', tasks: names(found, 'task '), excluded: names(found, 'exclude ')]
        } finally {
            probeFile.delete()
            requestFile.delete()
            initScript.delete()
        }
    }

    private static List<String> names(List<String> lines, String prefix) {
        lines.findAll { it.startsWith(prefix) }.collect { it.substring(prefix.length()) }
    }

    /** The task that the argument at the index excludes, also if its name is the next argument. Null if it is no exclusion. */
    private static String excludedTask(List<String> arguments, int index) {
        String argument = arguments[index]
        if (argument in ['-x', '--exclude-task']) return index + 1 < arguments.size() ? arguments[index + 1] : null
        if (argument.startsWith('--exclude-task=')) return argument.substring('--exclude-task='.length())
        argument.startsWith('-x') ? argument.substring(2) : null
    }

    private static List<String> excludedTasks(List<String> arguments) {
        arguments.indices.collect { excludedTask(arguments, it) }.findAll { it }
    }

    /** Gradle fails if a task to exclude does not exist, although there is nothing to exclude then. */
    private static List<String> withoutMissingExclusions(List<String> arguments, List<String> found, List<String> warnings) {
        List<String> result = []
        for (int i = 0; i < arguments.size(); i++) {
            String excluded = excludedTask(arguments, i)
            boolean separate = arguments[i] in ['-x', '--exclude-task']
            if (excluded && !(excluded in found)) {
                warnings << "Gradle task '${excluded}' to exclude was not found".toString()
                if (separate) i++
            } else {
                result << arguments[i]
                if (excluded && separate) result << arguments[++i]
            }
        }
        result
    }

    /** Leaves out options that Gradle itself does not have, with their values. */
    private static List<String> withoutTaskOptions(List<String> arguments, String task, List<String> warnings) {
        List<String> result = []
        for (int i = 0; i < arguments.size(); i++) {
            String option = arguments[i].takeWhile { it != '=' }
            if (!option.startsWith('--') || option.substring(2) in GRADLE_OPTIONS) {
                result << arguments[i]
                continue
            }
            warnings << "option ${option} was left out, because its Gradle task '${task}' was not found".toString()
            if (!arguments[i].contains('=') && i + 1 < arguments.size() && !arguments[i + 1].startsWith('-')) i++
        }
        result
    }

    private static List<String> probeArguments(List<String> arguments) {
        List<String> result = []
        for (int i = 0; i < arguments.size(); i++) {
            String argument = arguments[i]
            if (argument in PROBE_OPTIONS) {
                result << argument
                if (++i < arguments.size()) result << arguments[i]
            } else if (argument in PROBE_FLAGS || PROBE_OPTIONS.any { argument.startsWith(it.startsWith('--') ? it + '=' : it) }) {
                result << argument
            }
        }
        result
    }

    private static List<String> command(String executable, List<String> arguments) {
        GradleCommandLine.build(executable, arguments, isWindows())
    }

    private static boolean isWindows() { System.getProperty('os.name').toLowerCase().contains('win') }
}
