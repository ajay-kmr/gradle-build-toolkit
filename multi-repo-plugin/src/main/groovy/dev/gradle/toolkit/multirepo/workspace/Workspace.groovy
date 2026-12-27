package dev.gradle.toolkit.multirepo.workspace

import org.gradle.api.GradleException

import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes

/** The workspace as a task sees it while it runs. */
class Workspace {
    final Map<String, String> values
    final WorkspaceSettings settings
    final File directory
    final File localRepository
    final List<WorkspaceRepository> repositories

    Workspace(Map<String, String> values, Map<String, String> environment, Map<String, String> options = [:]) {
        this.values = values
        settings = new WorkspaceSettings(new File(values.settingsFile), values.formerPrefix, environment, options)
        directory = new File(values.directory)
        if (!(values.group ==~ /[A-Za-z0-9_-]+(\.[A-Za-z0-9_-]+)*/)) {
            throw new GradleException("workspace.group must be the Maven group of the repositories, such as com.example, not '${values.group}'")
        }
        // cleanAll can delete this directory, so it can be neither the workspace, nor outside it, nor a repository.
        if (!(values.localRepository ==~ /\.[A-Za-z0-9_-]+/) || values.localRepository.equalsIgnoreCase('.git')) {
            throw new GradleException("workspace.localRepository must be a hidden directory directly in the workspace, such as .repository, not '${values.localRepository}'")
        }
        localRepository = new File(directory, values.localRepository)
        if (Files.isSymbolicLink(localRepository.toPath())) throw new GradleException("$localRepository must not be a symbolic link")
        repositories = WorkspaceRepository.read(new File(values.repositoryList), directory)
        List<String> unknown = settings.only() - repositories*.name
        if (unknown) throw new GradleException("WORKSPACE_ONLY: not in ${values.repositoryList}: ${unknown.join(', ')}")
    }

    List<WorkspaceRepository> selected() {
        List<String> only = settings.only()
        only ? repositories.findAll { it.name in only } : repositories
    }

    boolean hasTool() { values.toolDirectory }
    File toolDirectory() { new File(values.toolDirectory) }

    boolean toolPublished() {
        def (String group, String name) = values.toolPublishedAs.split(':') as List
        hasArtifact(group, name, 'jar')
    }

    /** A BOM is published as a POM, without a JAR. */
    boolean published(WorkspaceRepository repository) {
        hasArtifact(values.group, repository.name, repository.type == 'bom' ? 'pom' : 'jar')
    }

    private boolean hasArtifact(String group, String name, String extension) {
        File module = new File(localRepository, group.replace('.', '/') + '/' + name)
        ((module.listFiles() ?: []) as List<File>).any { version ->
            version.directory && (version.list() ?: []).any { it.startsWith(name + '-') && it.endsWith('.' + extension) }
        }
    }

    /** Variables for the processes of the repositories: a kept JAVA_HOME reaches them too. */
    Map<String, String> childEnvironment() {
        settings.values.JAVA_HOME ? [JAVA_HOME: settings.values.JAVA_HOME] : [:]
    }

    void deleteLocalRepository() {
        if (!localRepository.exists()) return
        Files.walkFileTree(localRepository.toPath(), new SimpleFileVisitor<Path>() {
            FileVisitResult visitFile(Path file, BasicFileAttributes attributes) { Files.delete(file); FileVisitResult.CONTINUE }
            FileVisitResult postVisitDirectory(Path folder, IOException error) {
                if (error) throw error
                Files.delete(folder)
                FileVisitResult.CONTINUE
            }
        })
    }

    /** Half the processors, but at most one repository for each 6 GB of memory: each has a Gradle daemon and test JVMs. */
    static int defaultJobs() {
        int jobs = Runtime.runtime.availableProcessors().intdiv(2)
        def system = java.lang.management.ManagementFactory.operatingSystemMXBean
        if (system instanceof com.sun.management.OperatingSystemMXBean) {
            jobs = Math.min(jobs, (system.totalMemorySize / (6L << 30)) as int)
        }
        Math.max(1, jobs)
    }
}
