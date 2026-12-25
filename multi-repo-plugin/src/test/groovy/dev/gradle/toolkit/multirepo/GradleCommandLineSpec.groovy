package dev.gradle.toolkit.multirepo

import dev.gradle.toolkit.multirepo.gradle.GradleCommandLine
import spock.lang.Specification

class GradleCommandLineSpec extends Specification {
    def "starts Gradle directly outside Windows"() {
        expect:
        GradleCommandLine.build('gradle', ['build', '-Pwho=you and me'], false) == ['gradle', 'build', '-Pwho=you and me']
    }

    def "on Windows, cmd.exe gets one command line in an extra pair of quotes"() {
        expect:
        GradleCommandLine.build(executable, arguments, true) == ['cmd.exe', '/s', '/c', expected]

        where:
        executable                         | arguments                     | expected
        'gradle'                           | ['build']                     | '"gradle build"'
        'C:\\My Projects\\core\\gradlew.bat' | ['build', '-Pwho=you and me'] | '""C:\\My Projects\\core\\gradlew.bat" build "-Pwho=you and me""'
        'C:\\a&b\\gradlew.bat'             | ['build', '']                 | '""C:\\a&b\\gradlew.bat" build """'
    }
}
