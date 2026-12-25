package dev.gradle.toolkit.multirepo.gradle

/** Builds the command that starts Gradle or a Gradle Wrapper. */
class GradleCommandLine {
    static List<String> build(String executable, List<String> arguments, boolean windows) {
        if (windows) {
            // Only cmd.exe can run gradle.bat or find it on the PATH. With /s it removes exactly the outer quotes.
            return ['cmd.exe', '/s', '/c', '"' + ([executable] + arguments).collect { quote(it) }.join(' ') + '"']
        }
        // A script without the executable bit still runs in a shell. Setting the bit would change the repository.
        File script = new File(executable)
        (script.isFile() && !script.canExecute() ? ['/bin/sh', executable] : [executable]) + arguments
    }

    private static String quote(String argument) {
        argument.isEmpty() || argument =~ /[\s&|<>()^]/ ? '"' + argument + '"' : argument
    }
}
