package dev.gradle.toolkit.multirepo.workspace

import dev.gradle.toolkit.multirepo.process.CommandLineMask
import dev.gradle.toolkit.multirepo.process.ProcessRunner
import org.gradle.api.GradleException

/** Commands that go through all repositories one after another and do not stop at a failure. */
class WorkspaceCommands {
    final logger
    final Workspace workspace
    private final List<Map<String, String>> rows = []

    WorkspaceCommands(logger, Workspace workspace) {
        this.logger = logger
        this.workspace = workspace
    }

    /** Clones every repository that is not there yet, from the base URL and its name. */
    void cloneMissing(List<String> options) {
        String base = workspace.settings.values.WORKSPACE_GIT_URL ?: workspace.values.gitUrl ?: originBase()
        if (!base) throw new GradleException('cloneAll needs the URL the repositories are below, without the name: --url=git@github.com:<owner>')
        base = base.replaceAll('/+$', '')
        workspace.selected().each { repository ->
            if (new File(repository.directory, '.git').exists()) {
                row(repository, 'SKIPPED', 'already in the workspace')
            } else if (repository.directory.exists()) {
                row(repository, 'FAILED', 'the directory exists and is not a Git repository')
            } else {
                execute(repository, workspace.directory, ['git', 'clone'] + options + ["$base/${repository.name}.git".toString(), repository.directory.path], [:])
            }
        }
        finish('git clone')
    }

    /** The place of this project's own origin: its siblings are there too. */
    private String originBase() {
        String url = StepProcess.capture(new File(workspace.values.projectDirectory), ['git', 'remote', 'get-url', 'origin'])?.trim()
        int end = url ? Math.max(url.lastIndexOf('/'), url.lastIndexOf(':')) : -1
        end < 0 ? null : url.charAt(end) == (':' as char) ? url.substring(0, end + 1) + '.' : url.substring(0, end)
    }

    /** Commits what is staged. A repository without staged changes is skipped. */
    void commit(String message) {
        git(['commit', '-m', message]) { WorkspaceRepository repository ->
            // Succeeds only if nothing is staged
            StepProcess.capture(repository.directory, ['git', 'diff', '--cached', '--quiet']) == null ? null : 'nothing staged to commit'
        }
    }

    /** Runs a Git command. {name} in an argument is the name of the repository. skipReason gives why one is left out, or null. */
    void git(List<String> arguments, Closure<String> skipReason = { null }) {
        if (arguments && arguments.first() == 'git') arguments = arguments.drop(1)
        if (!arguments) throw new GradleException('gitAll needs a Git command, for example: --args="pull"')
        String command = arguments.first()
        if (command == 'clone') throw new GradleException('Use cloneAll to clone the repositories')
        workspace.selected().each { repository ->
            if (!new File(repository.directory, '.git').exists()) {
                row(repository, 'SKIPPED', 'not in the workspace: see cloneAll')
                return
            }
            String reason = skipReason(repository)
            if (reason) {
                row(repository, 'SKIPPED', reason)
                return
            }
            List<String> actual = arguments.collect { it.replace('{name}', repository.name) }
            if (command in ['pull', 'push', 'fetch']) {
                List<String> remotes = (StepProcess.capture(repository.directory, ['git', 'remote']) ?: '').readLines()
                String remote = 'origin' in remotes ? 'origin' : remotes ? remotes.first() : null
                if (!remote) {
                    row(repository, 'SKIPPED', 'no remote')
                    return
                }
                if (arguments.size() == 1 && command != 'fetch' &&
                        StepProcess.capture(repository.directory, ['git', 'rev-parse', '-q', '--verify', '@{upstream}']) == null) {
                    if (command == 'pull') {
                        row(repository, 'SKIPPED', 'the branch has no upstream')
                        return
                    }
                    // The first push of a new branch: it is given its upstream.
                    actual = ['push', '-u', remote, 'HEAD']
                }
            }
            execute(repository, repository.directory, ['git'] + actual, [:])
        }
        finish('git ' + CommandLineMask.mask(arguments))
    }

    /** Runs a line of shell: /bin/sh, or cmd.exe on Windows. */
    void shell(String command) {
        if (!command?.trim()) throw new GradleException('execAll needs a command, for example: --command="git log -1"')
        workspace.selected().each { repository ->
            if (!repository.directory.directory) {
                row(repository, 'SKIPPED', 'not in the workspace: see cloneAll')
                return
            }
            execute(repository, repository.directory, ProcessRunner.shellCommand(command.replace('{name}', repository.name), StepProcess.WINDOWS),
                    workspace.childEnvironment() + [WORKSPACE_NAME: repository.name])
        }
        finish(CommandLineMask.mask(command))
    }

    private void execute(WorkspaceRepository repository, File directory, List<String> command, Map<String, String> environment) {
        logger.lifecycle('\n==> {}: {}', repository.name, CommandLineMask.mask(command))
        boolean ok = StepProcess.run(directory, command, environment) { logger.lifecycle(it) } == 0
        row(repository, ok ? 'OK' : 'FAILED')
    }

    private void row(WorkspaceRepository repository, String result, String note = '') {
        String branch = new File(repository.directory, '.git').exists() ?
                StepProcess.capture(repository.directory, ['git', 'symbolic-ref', '--short', '-q', 'HEAD'])?.trim() : null
        rows << [name: repository.name, branch: branch ?: '-', result: result, note: note]
    }

    private void finish(String title) {
        SummaryTables.commands(title, rows).each { logger.lifecycle(it) }
        int failed = rows.count { it.result == 'FAILED' } as int
        if (failed) throw new GradleException("Failed in $failed of ${rows.size()} repositories")
    }

    /** Shows branch, working tree and build configuration of each repository. */
    void status() {
        String format = '%-34s %-8s %-28s %-12s %-16s %-7s %s'
        logger.lifecycle(String.format(format, 'REPOSITORY', 'TYPE', 'BRANCH', 'TREE', 'VERSION', 'GRADLE', 'PUBLISHED'))
        workspace.selected().each { repository ->
            if (!new File(repository.directory, '.git').exists()) {
                logger.lifecycle(String.format('%-34s %s', repository.name, 'not a Git repository or missing'))
                return
            }
            String branch = StepProcess.capture(repository.directory, ['git', 'rev-parse', '--abbrev-ref', 'HEAD'])?.trim() ?: '?'
            int changes = (StepProcess.capture(repository.directory, ['git', 'status', '--porcelain']) ?: '').readLines().size()
            String version = '-', gradle = '-', published = '-'
            if (repository.gradleBuild) {
                version = property(new File(repository.directory, 'gradle.properties'), 'version') ?: '?'
                def match = (property(new File(repository.directory, 'gradle/wrapper/gradle-wrapper.properties'), 'distributionUrl') ?: '') =~ /gradle-(.+)-(bin|all)\.zip/
                gradle = match.find() ? match.group(1) : '?'
                if (repository.type in ['bom', 'library']) published = workspace.published(repository) ? 'yes' : 'no'
            }
            logger.lifecycle(String.format(format, repository.name, repository.type, branch, changes ? "$changes changed".toString() : 'clean', version, gradle, published))
        }
        logger.lifecycle('\nLocal repository: {}', workspace.localRepository)
        if (workspace.hasTool()) logger.lifecycle('{}: {} (published: {})', workspace.values.toolName, workspace.toolDirectory(), workspace.toolPublished() ? 'yes' : 'no')
    }

    private static String property(File file, String name) {
        if (!file.file) return null
        Properties properties = new Properties()
        file.withInputStream { properties.load(it) }
        properties.getProperty(name)
    }

    /** Shows the settings that a run would use. */
    void config(int jobs, List<String> gradleArguments) {
        def line = { String name, Object value -> logger.lifecycle(String.format('  %-24s %s', name, value)) }
        logger.lifecycle('Directories')
        line('Workspace', workspace.directory)
        line('Repository list', "${workspace.values.repositoryList} (${workspace.repositories.size()} repositories)")
        line('Local repository', workspace.localRepository)
        if (workspace.hasTool()) line(workspace.values.toolName, workspace.toolDirectory())
        logger.lifecycle('\nSettings (kept for this checkout in {}, as lines of NAME=value)', workspace.values.settingsFile)
        WorkspaceSettings.NAMES.each {
            line(it, workspace.settings.values[it] ? "${workspace.settings.values[it]} (from ${workspace.settings.sources[it]})" : '(not set)')
        }
        logger.lifecycle('\nThis run')
        line('Repositories at once', "$jobs (installAll: ${workspace.settings.number('WORKSPACE_JOBS') ?: 1})")
        line('Gradle arguments', CommandLineMask.mask(gradleArguments) ?: '(none)')
        line('Java that runs this', System.getProperty('java.version') + ', ' + System.getProperty('java.home'))
    }
}
