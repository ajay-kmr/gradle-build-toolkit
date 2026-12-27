package dev.gradle.toolkit.multirepo

import dev.gradle.toolkit.multirepo.workspace.WorkspaceRepository
import dev.gradle.toolkit.multirepo.workspace.WorkspaceSpec
import org.gradle.api.Project
import org.gradle.api.provider.Provider

class MultiRepoExtension {
    final Project project
    File baseDirectory
    final RepositoryRegistry repositories = new RepositoryRegistry()
    final ExecutionDefaults execution = new ExecutionDefaults()
    /** The operations of all groups in the order in which they were declared. */
    final List<Map> orderedOperations = []
    final OperationGroup gradle = new OperationGroup('gradle', orderedOperations)
    final OperationGroup commands = new OperationGroup('command', orderedOperations)
    final OperationGroup git = new OperationGroup('git', orderedOperations)
    final OperationGroup gitCommands = new OperationGroup('gitCommand', orderedOperations)
    final PlanRegistry plans = new PlanRegistry()
    /** Null without a workspace block. */
    WorkspaceSpec workspace
    private Closure workspaceDeclared = {}

    MultiRepoExtension(Project project) {
        this.project = project
        this.baseDirectory = project.rootProject.projectDir
    }

    void repositories(Closure closure) { repositories.configure(closure) }
    void execution(Closure closure) { execution.configure(closure) }
    void gradle(Closure closure) { gradle.configure(closure) }
    void commands(Closure closure) { commands.configure(closure) }
    void git(Closure closure) { git.configure(closure) }
    void gitCommands(Closure closure) { gitCommands.configure(closure) }
    void plans(Closure closure) { plans.configure(closure) }

    /** Declares repositories side by side in one directory. They can be used in plans too. */
    void workspace(Closure closure) {
        if (workspace) throw new IllegalArgumentException('workspace has already been configured')
        workspace = new WorkspaceSpec(project)
        closure.delegate = workspace
        closure.resolveStrategy = Closure.DELEGATE_FIRST
        closure.call()
        WorkspaceRepository.read(project.file(workspace.repositoryList), project.file(workspace.directory)).each {
            repositories.repository(it.name, it.directory.path)
        }
        workspaceDeclared.call(workspace)
    }

    void whenWorkspaceDeclared(Closure action) { workspaceDeclared = action }

    List<Map> operationGroups() { orderedOperations }

    void validate() {
        if (!baseDirectory) throw new IllegalArgumentException('multiRepo.baseDirectory must be configured')
        if (execution.commandTimeoutSeconds <= 0) throw new IllegalArgumentException('commandTimeoutSeconds must be greater than zero')
        execution.checkEnvironment()
        gradle.checkArguments()
        List<String> resolvedPaths = repositories.items.collect { RepositoryPaths.resolve(baseDirectory, it.path).path }
        if (resolvedPaths.unique(false).size() != resolvedPaths.size()) throw new IllegalArgumentException('The same repository path has been configured more than once')
        plans.items.each { plan ->
            plan.gradle.checkArguments()
            List<String> missing = (plan.repositories ?: []) - repositories.items*.name
            if (missing) throw new IllegalArgumentException("Plan '${plan.name}' references unknown repositories: ${missing}")
        }
    }
}

class RepositoryRegistry {
    final List<RepositorySpec> items = []

    void repository(String path) {
        String name = 'repo-' + Integer.toHexString(path.hashCode()).replace('-', 'n')
        repository(name, path)
    }

    void repository(String name, String path) {
        if (!name?.trim() || !path?.trim()) throw new IllegalArgumentException('Repository name and path must not be blank')
        if (items.any { it.name == name }) throw new IllegalArgumentException("Duplicate repository name '${name}'")
        items << new RepositorySpec(name: name, path: path)
    }

    void configure(Closure closure) { closure.delegate = this; closure.resolveStrategy = Closure.DELEGATE_FIRST; closure.call() }
}

class RepositorySpec { String name; String path }

/** Text settings that also accept providers. They are read only when a task needs them. */
class TextSettings {
    /** The text of a value or provider. Null and an unset provider mean the default. */
    static String read(Object value, String defaultText) {
        def actual = value instanceof Provider ? value.getOrNull() : value
        actual == null ? defaultText : actual.toString()
    }

    /** Rejects a wrong policy early. The task itself checks the value of a provider. */
    static Object checkedPolicy(Object value, String place = '') {
        if (value != null && !(value instanceof Provider) && !(value.toString() in ['CONTINUE', 'FAIL_FAST'])) {
            throw new IllegalArgumentException("Unsupported failurePolicy '${value}'${place}. Use CONTINUE or FAIL_FAST.")
        }
        value
    }
}

class ExecutionDefaults {
    private Object failurePolicy
    private Object verbose = false
    long commandTimeoutSeconds = 900
    private Object gradleCommand
    private Object gitExecutable
    Map<String, ?> environment = [:]

    void setFailurePolicy(Object value) { failurePolicy = TextSettings.checkedPolicy(value) }
    String getFailurePolicy() { TextSettings.read(failurePolicy, 'CONTINUE') }
    void setGradleCommand(Object value) { gradleCommand = value }
    String getGradleCommand() { TextSettings.read(gradleCommand, 'gradle') }
    void setGitExecutable(Object value) { gitExecutable = value }
    String getGitExecutable() { TextSettings.read(gitExecutable, 'git') }

    /** Accepts a boolean, the text true or false, or a provider of either. Null and an unset provider mean false. */
    void setVerbose(Object value) {
        if (!(value instanceof Provider)) verboseValue(value)
        verbose = value
    }

    boolean isVerbose() { verboseValue(verbose instanceof Provider ? verbose.getOrNull() : verbose) }

    private static boolean verboseValue(Object value) {
        // Any text counts as true in Groovy, also "false".
        if (value == null || value.toString() == 'false') return false
        if (value.toString() == 'true') return true
        throw new IllegalArgumentException("execution.verbose must be true or false, but was '${value}'")
    }

    /** Finds null values early. Providers are left alone: a missing one must fail only the tasks that need it. */
    void checkEnvironment() {
        environment.each { name, value ->
            if (value == null) throw new IllegalArgumentException("execution.environment value '${name}' must not be null")
        }
    }

    /** The environment with every value as text. */
    Map<String, String> environmentText() {
        environment.collectEntries { name, value ->
            def actual = value instanceof Provider ? value.getOrNull() : value
            if (actual == null) throw new IllegalArgumentException("execution.environment value '${name}' is not set")
            [(name.toString()): actual.toString()]
        }
    }

    void configure(Closure closure) { closure.delegate = this; closure.resolveStrategy = Closure.DELEGATE_FIRST; closure.call() }
}

class OperationGroup {
    private static final Map<String, String> BLOCKS = [gradle: 'gradle', command: 'commands', git: 'git', gitCommand: 'gitCommands']

    final String type
    /** Shared with the other groups of the same extension or plan, to keep the order between them. */
    private final List<Map> operations
    /** The Gradle operation and arguments of the current block, or of assignments outside a block. */
    private Map gradleOperation
    private List<String> gradleArguments = []

    OperationGroup(String type, List<Map> operations) { this.type = type; this.operations = operations }

    void configure(Closure closure) {
        Map outerOperation = gradleOperation
        List<String> outerArguments = gradleArguments
        gradleOperation = null
        gradleArguments = []
        closure.delegate = this
        closure.resolveStrategy = Closure.DELEGATE_FIRST
        closure.call()
        checkArguments()
        gradleOperation = outerOperation
        gradleArguments = outerArguments
    }

    void checkArguments() {
        if (gradleArguments && !gradleOperation) throw new IllegalArgumentException('gradle.arguments needs tasks in the same gradle block')
    }

    /** Like every assignment, a second one in the same block replaces the first. */
    void setTasks(List<String> tasks) {
        requireType('tasks', 'gradle')
        List<String> names = tasks.collect { it.toString() }
        String option = names.find { it.startsWith('-') }
        if (option) throw new IllegalArgumentException("'${option}' is an option, not a Gradle task. Use arguments = [...] for options.")
        if (!names) {
            operations.removeIf { it.is(gradleOperation) }
            gradleOperation = null
        } else if (gradleOperation) {
            gradleOperation.tasks = names
        } else {
            gradleOperation = [type: type, tasks: names, arguments: gradleArguments]
            operations << gradleOperation
        }
    }

    /** Options for the Gradle tasks of the same block, in any order with tasks. */
    void setArguments(List<String> arguments) {
        if (type != 'gradle') throw new IllegalArgumentException('arguments is supported only in a gradle block')
        gradleArguments = arguments.collect { it.toString() }
        if (gradleOperation) gradleOperation.arguments = gradleArguments
    }

    void command(String value) {
        requireType('command', 'command', 'gitCommand')
        operations << [type: type, command: value]
    }

    void status() { add('status') }
    void fetch(Closure closure = {}) { add('fetch', GitOptions.read('fetch', closure)) }
    void pull(Closure closure = {}) { add('pull', GitOptions.read('pull', closure)) }
    void push(Closure closure = {}) { add('push', GitOptions.read('push', closure)) }
    void checkout(Closure closure = {}) { add('checkout', GitOptions.read('checkout', closure)) }
    void createBranch(Closure closure = {}) { add('createBranch', GitOptions.read('createBranch', closure)) }
    void deleteBranch(Closure closure = {}) { add('deleteBranch', GitOptions.read('deleteBranch', closure)) }
    void merge(Closure closure = {}) { add('merge', GitOptions.read('merge', closure)) }
    void rebase(Closure closure = {}) { add('rebase', GitOptions.read('rebase', closure)) }
    void commit(Closure closure = {}) { add('commit', GitOptions.read('commit', closure)) }
    void stash() { add('stash') }
    void stashPop() { add('stashPop') }
    void reset(Closure closure = {}) { add('reset', GitOptions.read('reset', closure)) }
    void log(Closure closure = {}) { add('log', GitOptions.read('log', closure)) }
    void currentBranch() { add('currentBranch') }
    void remotes() { add('remotes') }

    private void add(String operation, Map args = [:]) {
        requireType(operation, 'git')
        operations << ([type: type, operation: operation] + args)
    }

    /** All groups offer the same methods, so that a wrong one gets a clear message. */
    private void requireType(String name, String... types) {
        if (type in types) return
        throw new IllegalArgumentException("'${name}' is not supported in a ${BLOCKS[type]} block. " +
                "Use it in a ${types.collect { BLOCKS[it] }.join(' or ')} block.")
    }
}

class PlanRegistry {
    final List<PlanSpec> items = []
    private Closure declared = {}

    void whenDeclared(Closure action) { declared = action }

    void plan(String name, Closure closure) {
        if (items.any { it.name == name }) throw new IllegalArgumentException("Duplicate plan '${name}'")
        if (!(name ==~ /[A-Za-z][A-Za-z0-9_-]*/)) throw new IllegalArgumentException("Invalid plan name '${name}'")
        def plan = new PlanSpec(name)
        if (items.any { it.taskName == plan.taskName }) throw new IllegalArgumentException('Plan names produce duplicate Gradle task names')
        closure.delegate = plan
        closure.resolveStrategy = Closure.DELEGATE_FIRST
        closure.call()
        items << plan
        declared.call(plan)
    }

    void configure(Closure closure) { closure.delegate = this; closure.resolveStrategy = Closure.DELEGATE_FIRST; closure.call() }
}

class PlanSpec {
    final String name
    /** Names of the selected repositories. Null, the default, selects all; an empty list selects none. */
    private List<String> repositories
    private Object failurePolicy
    final List<Map> operations = []
    final OperationGroup gradle = new OperationGroup('gradle', operations)
    final OperationGroup commands = new OperationGroup('command', operations)
    final OperationGroup git = new OperationGroup('git', operations)
    final OperationGroup gitCommands = new OperationGroup('gitCommand', operations)

    PlanSpec(String name) { this.name = name }

    String getTaskName() { 'multiRepoPlan' + name.split('[^A-Za-z0-9]+').collect { it.capitalize() }.join('') }
    void setFailurePolicy(Object value) { failurePolicy = TextSettings.checkedPolicy(value, " in plan '${name}'") }
    /** Null if the plan uses the policy of the execution block. */
    String getFailurePolicy() { TextSettings.read(failurePolicy, null) }
    List<String> getRepositories() { repositories }
    void setRepositories(List<?> names) {
        if (names == null) throw new IllegalArgumentException("Repositories of plan '${name}' must not be null")
        repositories = names.collect { it.toString() }
    }

    void gradle(Closure closure) { gradle.configure(closure) }
    void commands(Closure closure) { commands.configure(closure) }
    void git(Closure closure) { git.configure(closure) }
    void gitCommands(Closure closure) { gitCommands.configure(closure) }
}
