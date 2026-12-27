package dev.gradle.toolkit.multirepo.workspace

import org.gradle.api.Project

/** The workspace block: repositories side by side in one directory, built in dependency order. */
class WorkspaceSpec {
    private final Project project

    /** The directory that holds the repositories. */
    Object directory
    /** The file that lists the repositories, each after everything it depends on: lines of a name and a type. */
    Object repositoryList
    /** The settings of this checkout, lines of NAME=value. Git should ignore it. */
    Object settingsFile
    /** The Maven group of the repositories. */
    String group
    /** The local Maven repository, a hidden directory directly in the workspace. */
    String localRepository = '.repository'
    /** The Gradle task that starts the service. */
    String runTask = 'bootRun'
    /** Where cloneAll finds the repositories, without the name. Null: where the origin of this project is. */
    String gitUrl
    /** Variables for the checks of repositories of type 'script', besides WORKSPACE_REPOSITORY. */
    Map<String, ?> scriptEnvironment = [:]
    /** A former prefix of the settings that still works in environment variables, such as ACME_ for WORKSPACE_. */
    String formerSettingPrefix

    private final Map<String, String> buildTool = [:]

    WorkspaceSpec(Project project) {
        this.project = project
        directory = project.rootDir.parentFile
        repositoryList = project.file('repositories.conf')
        settingsFile = project.file('workspace.local.conf')
    }

    /** A Gradle build whose plugins the repositories use. It is published to the local repository before anything else. */
    void buildTool(Closure closure) {
        def spec = new BuildToolSpec()
        closure.delegate = spec
        closure.resolveStrategy = Closure.DELEGATE_FIRST
        closure.call()
        if (!spec.directory || !spec.publishUrlProperty || !spec.publishedAs) {
            throw new IllegalArgumentException('workspace.buildTool needs directory, publishUrlProperty and publishedAs')
        }
        File toolDirectory = project.file(spec.directory)
        buildTool.putAll([toolDirectory: toolDirectory.path, toolName: spec.name ?: toolDirectory.name,
                          toolPublishUrlProperty: spec.publishUrlProperty, toolPublishedAs: spec.publishedAs])
    }

    /** Everything a task needs, as text. */
    Map<String, String> values() {
        Map<String, String> values = [
                directory      : project.file(directory).path,
                repositoryList : project.file(repositoryList).path,
                settingsFile   : project.file(settingsFile).path,
                projectDirectory: project.projectDir.path,
                group          : group ?: '',
                localRepository: localRepository ?: '',
                runTask        : runTask ?: '',
                gitUrl         : gitUrl ?: '',
                formerPrefix   : formerSettingPrefix ?: '']
        values + buildTool
    }
}

class BuildToolSpec {
    String name
    Object directory
    /** The Gradle property that tells the build where to publish. */
    String publishUrlProperty
    /** The group and name of a module that is there once the build is published, such as com.example:my-plugin. */
    String publishedAs
}
