package dev.gradle.toolkit.multirepo.workspace

/** One line of the repository list. */
class WorkspaceRepository {
    static final Map<String, String> TYPES = [
            bom    : 'publishes dependency versions that the others use',
            library: 'publishes an artifact',
            service: 'an application',
            tool   : 'a Gradle build that publishes nothing: its check task runs after the service',
            script : 'not a Gradle build: its checks.sh runs after the service',
            checks : 'tests over all the others, given the workspace directory',
            other  : 'not built: it is listed for the Git commands']

    String name
    String type
    File directory
    /** The names of the repositories that this one needs, directly or not. */
    Set<String> needs = [] as Set

    boolean isPublished() { type in ['bom', 'library', 'service'] }
    boolean isGradleBuild() { !(type in ['script', 'other']) }
    String toString() { name }

    static List<WorkspaceRepository> read(File list, File workspace) {
        if (!list.isFile()) throw new IllegalArgumentException("Repository list not found: $list")
        List<WorkspaceRepository> result = []
        list.readLines('UTF-8').each { line ->
            List<String> words = line.trim().split(/\s+/) as List
            if (!words[0] || words[0].startsWith('#')) return
            String name = words[0]
            String type = words[1]
            if (!(name ==~ /[A-Za-z0-9_-][A-Za-z0-9._-]*/)) throw new IllegalArgumentException("$list: '$name' is not the name of a directory")
            if (!(type in TYPES.keySet())) {
                throw new IllegalArgumentException("$list: the type of '$name' must be one of ${TYPES.keySet().join(', ')}, not '${type ?: ''}'")
            }
            if (result.any { it.name == name }) throw new IllegalArgumentException("$list: '$name' is listed twice")
            result << new WorkspaceRepository(name: name, type: type, directory: new File(workspace, name))
        }
        if (!result) throw new IllegalArgumentException("$list lists no repository")
        result
    }

    /**
     * Fills in what each repository needs. Only one listed before another can be needed by it, so there are no cycles. A
     * name anywhere in the Gradle files counts, also in a comment: at worst a repository waits when it need not.
     */
    static void findNeeds(List<WorkspaceRepository> repositories) {
        repositories.eachWithIndex { repository, index ->
            String text = repository.type in ['bom', 'library', 'service'] ? gradleFiles(repository.directory) : ''
            repositories.take(index).findAll { it.type != 'other' }.each { earlier ->
                boolean needed
                switch (repository.type) {
                    case 'checks': needed = true; break
                    case ['script', 'tool', 'other']: needed = earlier.published; break
                    default: needed = earlier.type == 'bom' || text.contains(earlier.name)
                }
                if (needed) repository.needs.addAll(earlier.needs + earlier.name)
            }
        }
    }

    private static String gradleFiles(File directory) {
        List<File> folders = [directory] + ((directory.listFiles() ?: []) as List<File>).findAll { it.directory }
        folders.collectMany { ((it.listFiles() ?: []) as List<File>) }
                .findAll { it.file && it.name ==~ /.*\.(gradle|gradle\.kts|toml)/ }
                .collect { it.getText('UTF-8') }.join('\n')
    }
}
