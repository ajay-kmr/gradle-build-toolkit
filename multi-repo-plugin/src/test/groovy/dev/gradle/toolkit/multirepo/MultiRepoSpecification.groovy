package dev.gradle.toolkit.multirepo

import dev.gradle.toolkit.testsupport.TestBuild
import org.gradle.testkit.runner.BuildResult
import spock.lang.Specification
import spock.lang.TempDir

import java.nio.file.Files
import java.nio.file.Path

/** A consumer build with two repository directories, core and api. */
abstract class MultiRepoSpecification extends Specification {
    @TempDir
    Path directory

    TestBuild build

    def setup() {
        build = TestBuild.in(directory)
        ['core', 'api'].each { Files.createDirectories(build.path(it)) }
    }

    /** Uses the Gradle that runs the consumer build, so nothing has to be installed or downloaded. */
    protected static final String REAL_GRADLE =
            "gradleCommand = new File(project.gradle.gradleHomeDir, 'bin/gradle').path"

    /** Applies the plugin with repositories core and api, then adds the rest to the build script. */
    protected void configure(String script, String rest = '') {
        build.apply('multi-repo', """
            multiRepo {
                repositories {
                    repository('core', 'core')
                    repository('api', 'api')
                }
                $script
            }
            $rest
        """)
    }

    /** Makes core and api Git repositories with one commit, and hides the Git configuration of this machine. */
    protected void gitRepositories() {
        ['core', 'api'].each {
            build.file("$it/tracked.txt", 'original')
            build.git('init', '-q', '-b', 'main', it)
                    .git('-C', it, 'add', '-A')
                    .git('-C', it, 'commit', '-q', '-m', 'Initial')
        }
        [GIT_CONFIG_GLOBAL  : '/dev/null', GIT_CONFIG_SYSTEM: '/dev/null',
         GIT_AUTHOR_NAME    : 'T', GIT_AUTHOR_EMAIL: 't@example.com',
         GIT_COMMITTER_NAME : 'T', GIT_COMMITTER_EMAIL: 't@example.com'].each { name, value -> build.env(name, value) }
    }

    protected static boolean hasSummary(BuildResult result, int successful, int failed, int skipped, int timedOut) {
        String expected = "Successful: $successful | Failed: $failed | Skipped: $skipped | Timed out: $timedOut"
        assert result.output.contains(expected)
        true
    }
}
