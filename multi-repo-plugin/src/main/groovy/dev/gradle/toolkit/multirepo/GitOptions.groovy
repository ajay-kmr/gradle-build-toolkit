package dev.gradle.toolkit.multirepo

import org.gradle.api.provider.Provider

/**
 * Delegate for the options block of one Git operation. Unknown options are rejected when set. Reading anything that
 * is not set raises MissingPropertyException, which makes Groovy look it up in the build script instead.
 */
class GitOptions {
    private static final Map<String, List<String>> SUPPORTED = [
            fetch       : ['remote', 'prune'],
            pull        : ['remote', 'branch'],
            push        : ['remote', 'branch'],
            checkout    : ['branch'],
            createBranch: ['branch'],
            deleteBranch: ['branch'],
            merge       : ['branch'],
            rebase      : ['branch'],
            commit      : ['all', 'message'],
            reset       : ['mode', 'target'],
            log         : ['count']
    ]

    private static final List<String> FLAGS = ['all', 'prune']

    private final String operationName
    private final Map<String, Object> values = [:]

    private GitOptions(String operationName) { this.operationName = operationName }

    static Map<String, Object> read(String operationName, Closure closure) {
        def options = new GitOptions(operationName)
        closure.delegate = options
        closure.resolveStrategy = Closure.DELEGATE_FIRST
        closure.call()
        options.@values
    }

    @Override
    void setProperty(String name, Object value) {
        List<String> supported = SUPPORTED[this.@operationName]
        if (!(name in supported)) {
            throw new IllegalArgumentException("Unknown option '${name}' for Git operation '${this.@operationName}'. " +
                    "Supported options: ${supported.join(', ')}")
        }
        // A provider is read only when a task needs it, so that a missing value does not fail other tasks.
        this.@values.put(name, value instanceof Provider ? value : checked(name, value))
    }

    /** The operation with the values of its providers. */
    static Map<String, Object> resolve(Map<String, Object> operation) {
        operation.collectEntries { name, value -> [(name): value instanceof Provider ? resolved(name, value) : value] }
    }

    private static Object resolved(String name, Provider<?> provider) {
        Object value = provider.getOrNull()
        if (value == null) throw new IllegalArgumentException("Git option '${name}' is not set")
        checked(name, value)
    }

    private static Object checked(String name, Object value) {
        if (value == null) throw new IllegalArgumentException("Git option '${name}' must not be null")
        if (name in FLAGS) {
            // Text such as a Gradle property is not a boolean yet, and "false" would count as true.
            if (value.toString() in ['true', 'false']) return value.toString().toBoolean()
            throw new IllegalArgumentException("Git option '${name}' must be true or false")
        }
        if (value instanceof CharSequence || value instanceof Number || value instanceof Boolean) return value.toString()
        throw new IllegalArgumentException("Git option '${name}' must be text, a number or a boolean")
    }

    @Override
    Object getProperty(String name) {
        if (this.@values.containsKey(name)) {
            Object value = this.@values.get(name)
            return value instanceof Provider ? resolved(name, value) : value
        }
        throw new MissingPropertyException(name, GitOptions)
    }
}
