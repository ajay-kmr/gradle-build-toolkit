package dev.gradle.toolkit.multirepo

import org.gradle.testkit.runner.GradleRunner
import spock.lang.Specification
import spock.lang.TempDir

class MultiRepoPluginSpec extends Specification {
    @TempDir File testProjectDir

    def "plugin registers public execution tasks and accepts Groovy DSL configuration"() {
        given:
        new File(testProjectDir, 'settings.gradle').text = "rootProject.name = 'consumer'"
        new File(testProjectDir, 'build.gradle').text = """
            plugins { id 'dev.gradle.toolkit.multi-repo' }
            multiRepo {
                repositories {
                    repository('sample', '.')
                    repository('../another')
                }
                gradle { tasks = ['clean', 'build'] }
                commands { command 'echo hello' }
                git { status() }
                plans {
                    plan('verify') {
                        repositories = ['sample']
                        gradle { tasks = ['help'] }
                        git { status() }
                    }
                }
            }
        """

        when:
        def result = GradleRunner.create().withProjectDir(testProjectDir)
                .withPluginClasspath().withArguments('tasks', '--all').build()

        then:
        result.output.contains('multiRepoGradle')
        result.output.contains('multiRepoCommand')
        result.output.contains('multiRepoGit')
        result.output.contains('multiRepoGitCommand')
        result.output.contains('multiRepoRun')
        result.output.contains('multiRepoPlanVerify')
    }
}
