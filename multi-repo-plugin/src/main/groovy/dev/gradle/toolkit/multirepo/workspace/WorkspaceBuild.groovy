package dev.gradle.toolkit.multirepo.workspace

import dev.gradle.toolkit.multirepo.gradle.GradleCommandLine
import dev.gradle.toolkit.multirepo.process.CommandLineMask
import org.gradle.api.GradleException

/** Builds, tests, checks, cleans and runs the repositories of a workspace. */
class WorkspaceBuild {
    private static final String CHECKS_SCRIPT = 'checks.sh'

    final logger
    final Workspace workspace
    final List<String> gradleArguments
    final Map<String, String> scriptEnvironment
    final int jobs
    private final List<StepResult> rows = []
    private final long started = System.nanoTime()

    WorkspaceBuild(logger, Workspace workspace, List<String> gradleArguments, Map<String, String> scriptEnvironment, int jobs) {
        this.logger = logger
        this.workspace = workspace
        // First, so that the same property among the arguments of the user wins.
        Integer forks = workspace.settings.number('WORKSPACE_TEST_FORKS')
        this.gradleArguments = (forks ? ["-PtestMaxParallelForks=$forks".toString()] : []) + gradleArguments
        this.scriptEnvironment = scriptEnvironment
        this.jobs = jobs
        WorkspaceRepository.findNeeds(workspace.repositories)
    }

    void build() {
        summarized {
            if (workspace.settings.only()) publishTool() else tool(['build', 'publish'], 'build')
            each('build') { repository -> tasks(repository, ['build', 'publish']) }
            applications()
        }
    }

    void install() {
        summarized {
            publishTool()
            each('install') { repository -> repository.published ? ['assemble', 'publish'] : null }
            logger.lifecycle('\nInstalled without tests and checks. Libraries: {}', workspace.localRepository)
            applications()
        }
    }

    void test() {
        summarized {
            publishTool()
            if (workspace.settings.only()) publishMissing()
            each('test') { repository -> tasks(repository, [repository.type == 'bom' ? 'check' : 'test', 'publish']) }
        }
    }

    void check() {
        summarized {
            publishTool()
            // What the checks read from the local repository.
            steps(workspace.repositories.findAll { it.type == 'service' }, 'publish', true) { ['publish'] }
            each('check') { repository -> tasks(repository, null) }
        }
    }

    void clean(boolean deleteLocalRepository) {
        summarized {
            // Gradle needs the plugins of a repository to clean it.
            if (workspace.hasTool() && !workspace.toolPublished()) publishTool()
            List<WorkspaceRepository> plan = workspace.selected().findAll { it.published || it.type == 'checks' }
            // Cleaning one repository does not touch another.
            steps(plan, 'clean', false) { ['clean'] }
            if (deleteLocalRepository) {
                logger.lifecycle('\n==> [clean] {}', workspace.localRepository)
                workspace.deleteLocalRepository()
            }
        }
    }

    /** Runs the first service until it ends or is stopped. */
    void run(List<String> arguments) {
        WorkspaceRepository service = workspace.repositories.find { it.type == 'service' }
        if (!service) throw new GradleException("${workspace.values.repositoryList} lists no service to run")
        summarized {
            publishTool()
            publishMissing()
        }
        logger.lifecycle('\n==> [run] {}', service)
        List<String> command = gradleCommand(service.directory, [workspace.values.runTask] + arguments + gradleArguments)
        logger.lifecycle('$ {}', CommandLineMask.mask(command))
        int code = StepProcess.run(service.directory, command, workspace.childEnvironment()) { logger.lifecycle(it) }
        if (code != 0) throw new GradleException("$service ended with exit code $code")
    }

    /** The tasks of a repository: those given if it is published, its tests or checks if not. Null leaves it out. */
    private static List<String> tasks(WorkspaceRepository repository, List<String> publishedTasks) {
        switch (repository.type) {
            case 'other': return null
            case 'script': return []
            case 'tool': return ['check']
            case 'checks': return ['test']
            default: return publishedTasks
        }
    }

    private void each(String label, Closure<List<String>> tasks) {
        steps(workspace.selected().findAll { tasks.call(it) != null }, label, true, tasks)
    }

    /** Publishes what the service needs and is not in the local repository, without tests. */
    private void publishMissing() {
        steps(workspace.repositories.findAll { it.type in ['bom', 'library'] && !workspace.published(it) }, 'publish', true) { ['assemble', 'publish'] }
    }

    private void steps(List<WorkspaceRepository> plan, String label, boolean ordered, Closure<List<String>> tasks) {
        List<StepResult> failures = []
        boolean success = new StepScheduler(logger, jobs).run(plan, ordered, { WorkspaceRepository repository, Closure line, Integer forks ->
            line.call('')
            line.call("==> [$label] $repository".toString())
            repository.type == 'script' ? script(repository, label, line) :
                    gradle(repository.name, repository.directory, tasks.call(repository), label, forks, repository.type == 'checks' ?
                            ['-PworkspaceDir=' + workspace.directory.path] : [], line)
        }) { StepResult result ->
            rows << result
            if (!result.ok) failures << result
        }
        if (!success) throw new GradleException("Failed: ${failures*.name.join(', ')}. The steps after it were not run.")
    }

    private void publishTool() { tool(['publish'], 'publish') }

    private void tool(List<String> tasks, String label) {
        if (!workspace.hasTool()) return
        logger.lifecycle('\n==> [{}] {}', label, workspace.values.toolName)
        String url = "-P${workspace.values.toolPublishUrlProperty}=${workspace.localRepository.toURI()}"
        StepResult result = gradle(workspace.values.toolName, workspace.toolDirectory(), tasks, label, null, [url], { logger.lifecycle(it) })
        rows << result
        if (!result.ok) throw new GradleException("Failed: ${result.name}. The steps after it were not run.")
    }

    private StepResult gradle(String name, File directory, List<String> tasks, String label, Integer forks, List<String> arguments, Closure line) {
        StepResult result = new StepResult(name: name, step: label)
        String problem = problem(directory)
        if (problem) {
            line.call("ERROR: $name: $problem".toString())
            result.note = problem
            return result
        }
        boolean runsTests = tasks.any { it in ['build', 'test', 'check'] }
        boolean runsQuality = tasks.any { it in ['build', 'check'] } && directory != toolDirectoryOrNull()
        List<String> share = runsTests && forks && !workspace.settings.values.WORKSPACE_TEST_FORKS && !setsForks(directory) ?
                ["-PtestMaxParallelForks=$forks".toString()] : []
        List<String> command = gradleCommand(directory, tasks + arguments + share + gradleArguments)
        line.call('$ ' + CommandLineMask.mask(command))
        // File systems may keep the time of a file in whole seconds.
        long since = System.currentTimeMillis().intdiv(1000) * 1000
        long begin = System.nanoTime()
        result.ok = StepProcess.run(directory, command, workspace.childEnvironment(), line) == 0
        result.seconds = secondsSince(begin)
        if (runsTests) {
            Map counts = BuildReports.tests(directory, since)
            // Gradle did not repeat tests that are up to date: the counts are those of the last run, of the same code.
            // After a failure an older report says nothing about this run.
            Map shown = result.ok ? counts : counts.fresh
            result.tests = shown.tests
            result.failed = shown.failed
            result.skipped = shown.skipped
            if (result.ok && counts.reports && !counts.fresh.reports) result.note = 'tests up to date'
            if (!result.ok && !shown.reports) result.note = 'before the tests ran'
            if (!result.ok && shown.failed) result.note = 'reports: ' + new File(directory, 'build/reports/tests')
        }
        if (runsQuality) result.quality = BuildReports.quality(directory, result.ok ? 0L : since)
        result
    }

    /** Not a Gradle build: runs its checks.sh, told where the libraries are published. */
    private StepResult script(WorkspaceRepository repository, String label, Closure line) {
        StepResult result = new StepResult(name: repository.name, step: label)
        if (!new File(repository.directory, CHECKS_SCRIPT).file) {
            result.note = CHECKS_SCRIPT + ' is missing'
            line.call("ERROR: $repository: ${result.note} in ${repository.directory}".toString())
            return result
        }
        List<String> output = []
        long begin = System.nanoTime()
        Map<String, String> environment = workspace.childEnvironment() + [WORKSPACE_REPOSITORY: workspace.localRepository.path] + scriptEnvironment
        try {
            result.ok = StepProcess.run(repository.directory, [bash(), CHECKS_SCRIPT], environment) { String text ->
                if (text ==~ /(Ran [0-9]+ tests? in |OK \(|FAILED \().*/) output << text
                line.call(text)
            } == 0
        } catch (IOException exception) {
            result.note = 'Bash was not found'
            line.call("ERROR: $repository: its $CHECKS_SCRIPT needs Bash. ${exception.message}".toString())
        }
        result.seconds = secondsSince(begin)
        Map<String, Integer> counts = BuildReports.unittest(output)
        result.tests = counts.tests
        result.failed = counts.failed
        result.skipped = counts.skipped
        result
    }

    /** On Windows the Bash of Git: the one on the PATH may be that of WSL, which sees other paths. */
    private static String bash() {
        if (!StepProcess.WINDOWS) return 'bash'
        String git = StepProcess.capture(new File('.').absoluteFile, ['git', '--exec-path'])
        File folder = git ? new File(git.trim()) : null
        while (folder) {
            File bash = new File(folder, 'bin/bash.exe')
            if (bash.file) return bash.path
            folder = folder.parentFile
        }
        'bash'
    }

    static List<String> gradleCommand(File directory, List<String> arguments) {
        String wrapper = new File(directory, StepProcess.WINDOWS ? 'gradlew.bat' : 'gradlew').path
        List<String> console = arguments.any { it == '--console' || it.startsWith('--console=') } ? [] : ['--console=plain']
        GradleCommandLine.build(wrapper, console + arguments, StepProcess.WINDOWS)
    }

    private static String problem(File directory) {
        if (!directory.directory) return "directory not found: $directory"
        String wrapper = StepProcess.WINDOWS ? 'gradlew.bat' : 'gradlew'
        List<String> missing = [wrapper, 'gradle/wrapper/gradle-wrapper.jar'].findAll { !new File(directory, it).file }
        if (!['settings.gradle', 'settings.gradle.kts'].any { new File(directory, it).file }) missing << 'settings.gradle'
        missing ? "missing in $directory: ${missing.join(', ')}" : null
    }

    private static boolean setsForks(File directory) {
        File properties = new File(directory, 'gradle.properties')
        properties.file && properties.readLines('UTF-8').any { it.startsWith('testMaxParallelForks') }
    }

    private File toolDirectoryOrNull() { workspace.hasTool() ? workspace.toolDirectory() : null }

    private void applications() {
        workspace.selected().findAll { it.type == 'service' }.each { logger.lifecycle('Executable JAR: {}', new File(it.directory, 'build/libs')) }
    }

    private static long secondsSince(long nanos) { (System.nanoTime() - nanos).intdiv(1_000_000_000L) }

    /** Shows the table after a failure too. */
    private void summarized(Closure work) {
        boolean success = false
        try {
            work.call()
            success = true
        } finally {
            if (rows) SummaryTables.steps(rows, success, jobs, secondsSince(started)).each { logger.lifecycle(it) }
            if (Thread.currentThread().interrupted) logger.lifecycle('Interrupted: the steps that were running are not in the table.')
        }
    }
}
