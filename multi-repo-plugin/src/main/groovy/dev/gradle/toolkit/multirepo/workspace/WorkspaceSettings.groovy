package dev.gradle.toolkit.multirepo.workspace

import org.gradle.api.GradleException

/** The settings of a run: an option of the task wins over the environment, and that over the file of this checkout. */
class WorkspaceSettings {
    static final List<String> NAMES = ['WORKSPACE_TOOLKIT_DIR', 'WORKSPACE_ONLY', 'WORKSPACE_GIT_URL', 'WORKSPACE_JOBS',
                                       'WORKSPACE_TEST_FORKS', 'JAVA_HOME']

    final Map<String, String> values = [:]
    final Map<String, String> sources = [:]
    final List<String> warnings = []

    WorkspaceSettings(File file, String formerPrefix, Map<String, String> environment, Map<String, String> options = [:]) {
        Map<String, String> kept = read(file)
        NAMES.each { name ->
            String former = formerPrefix && name.startsWith('WORKSPACE_') ? formerPrefix + name.substring('WORKSPACE_'.length()) : null
            if (options[name]) set(name, options[name], 'option')
            else if (environment[name]) set(name, environment[name], 'environment')
            else if (former && environment[former]) set(name, environment[former], "environment: $former")
            else if (kept[name]) set(name, kept[name], file.path)
        }
        (kept.keySet() - NAMES).each { warnings << "$file: unknown setting '$it' is ignored".toString() }
    }

    private void set(String name, String value, String source) {
        values[name] = value
        sources[name] = source
    }

    static Map<String, String> read(File file) {
        Map<String, String> result = [:]
        if (!file.isFile()) return result
        file.readLines('UTF-8').each { line ->
            int equals = line.indexOf('=')
            if (line.startsWith('#') || equals <= 0) return
            result[line.substring(0, equals).trim()] = line.substring(equals + 1).trim()
        }
        result
    }

    /** The names in WORKSPACE_ONLY, or an empty list for all repositories. */
    List<String> only() { (values.WORKSPACE_ONLY ?: '').split(/[\s,]+/).findAll { it } }

    /** A number from 1, or null if it is not set. */
    Integer number(String name) {
        String text = values[name]
        if (text == null) return null
        if (!(text ==~ /[1-9][0-9]{0,3}/)) throw new GradleException("$name must be a number from 1, not '$text'.")
        text as Integer
    }
}
