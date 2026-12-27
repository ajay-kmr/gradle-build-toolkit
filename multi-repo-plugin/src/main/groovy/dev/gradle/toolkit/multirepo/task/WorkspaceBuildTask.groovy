package dev.gradle.toolkit.multirepo.task

import dev.gradle.toolkit.multirepo.workspace.Workspace
import dev.gradle.toolkit.multirepo.workspace.WorkspaceBuild
import dev.gradle.toolkit.multirepo.workspace.WorkspaceCommands
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault

/** Runs Gradle in the repositories, in dependency order. */
@DisableCachingByDefault(because = 'Runs external commands')
abstract class WorkspaceBuildTask extends WorkspaceTask {
    /** build, install, test, check, clean, run or config. */
    @Internal abstract Property<String> getMode()
    /** Options of this Gradle run that the runs in the repositories get too, such as --offline and -P properties. */
    @Internal abstract ListProperty<String> getInheritedArguments()
    @Internal abstract MapProperty<String, String> getScriptEnvironment()

    @Internal
    @Option(option = 'jobs', description = 'How many repositories run at the same time. Default: WORKSPACE_JOBS, or by processors and memory.')
    abstract Property<String> getJobs()

    @Internal
    @Option(option = 'test-forks', description = 'How many JVMs run the tests of a repository. Default: WORKSPACE_TEST_FORKS.')
    abstract Property<String> getTestForks()

    @Internal
    @Option(option = 'gradle-args', description = 'More arguments for Gradle in the repositories, for example "--info --stacktrace".')
    abstract Property<String> getGradleArgs()

    @Internal
    @Option(option = 'fresh', description = 'Run every Gradle task again and take nothing from the build cache.')
    abstract Property<Boolean> getFresh()

    @Override
    protected Map<String, String> options() {
        super.options() + [WORKSPACE_JOBS: jobs.getOrNull(), WORKSPACE_TEST_FORKS: testForks.getOrNull()]
    }

    @TaskAction
    void run() {
        Workspace workspace = workspace()
        // Installing keeps the listed order, unless the user asks for several at the same time.
        int count = workspace.settings.number('WORKSPACE_JOBS') ?: mode.get() == 'install' ? 1 : Workspace.defaultJobs()
        List<String> arguments = inheritedArguments.get() + (fresh.getOrElse(false) ? ['--no-build-cache', '--rerun-tasks'] : []) + words(gradleArgs)
        if (mode.get() == 'config') {
            new WorkspaceCommands(logger, workspace).config(count, arguments)
            return
        }
        execute(new WorkspaceBuild(logger, workspace, arguments, scriptEnvironment.get(), count))
    }

    protected void execute(WorkspaceBuild build) {
        switch (mode.get()) {
            case 'build': build.build(); break
            case 'install': build.install(); break
            case 'test': build.test(); break
            case 'check': build.check(); break
            default: throw new IllegalArgumentException("Unknown mode '${mode.get()}'")
        }
    }
}
