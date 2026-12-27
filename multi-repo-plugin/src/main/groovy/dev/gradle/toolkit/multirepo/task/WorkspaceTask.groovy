package dev.gradle.toolkit.multirepo.task

import dev.gradle.toolkit.multirepo.git.RawGitArguments
import dev.gradle.toolkit.multirepo.workspace.Workspace
import org.gradle.api.DefaultTask
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault

/** A task over the repositories of the workspace block. The environment and the files are read when it runs. */
@DisableCachingByDefault(because = 'Runs external commands')
abstract class WorkspaceTask extends DefaultTask {
    @Internal abstract MapProperty<String, String> getWorkspaceValues()

    @Internal
    @Option(option = 'only', description = 'The repositories to use, separated by commas. Default: WORKSPACE_ONLY, or all.')
    abstract Property<String> getOnly()

    /** Options that win over the settings of the same meaning. */
    protected Map<String, String> options() { [WORKSPACE_ONLY: only.getOrNull()] }

    protected Workspace workspace() {
        def workspace = new Workspace(workspaceValues.get(), System.getenv(), options())
        workspace.settings.warnings.each { logger.warn(it) }
        workspace
    }

    protected static List<String> words(Property<String> text) { text.present ? RawGitArguments.parse(text.get()) : [] }
}
