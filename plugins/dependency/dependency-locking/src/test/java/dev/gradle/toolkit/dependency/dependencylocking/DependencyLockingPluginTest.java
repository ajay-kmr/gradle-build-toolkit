package dev.gradle.toolkit.dependency.dependencylocking;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DependencyLockingPluginTest {
    @TempDir
    Path dir;

    private static final String SCRIPT = """
            repositories { maven { url = 'repo' } }
            dependencies { implementation 'g:a:%s' }
            def files = configurations.runtimeClasspath.incoming.files
            tasks.register('resolve') {
                inputs.files(files)
                doLast { println files.files*.name }
            }
            """;

    @Test
    void failsOnDriftUntilRelocked() {
        TestBuild build = TestBuild.in(dir).mavenModule("g:a:1.0")
                .apply("core:java,dependency-locking", SCRIPT.formatted("1.+"));
        String warning = "No dependency versions are locked in root project 'consumer'";
        assertTrue(build.run("resolve").getOutput().contains(warning));
        assertFalse(build.run("dependencies", "--write-locks").getOutput().contains(warning));
        assertTrue(build.read("gradle.lockfile").contains("g:a:1.0=compileClasspath,runtimeClasspath"));
        build.mavenModule("g:a:1.1");
        String locked = build.run("resolve").getOutput();
        assertTrue(locked.contains("[a-1.0.jar]") && !locked.contains(warning), locked);
        assertTrue(build.runReusingCache("resolve").getOutput().contains("[a-1.0.jar]"));

        build.apply("core:java,dependency-locking", SCRIPT.formatted("1.1"));
        String output = build.fail("resolve").getOutput();
        assertTrue(output.contains("Could not resolve g:a:1.1"), output);
        build.run("dependencies", "--write-locks");
        assertTrue(build.run("resolve").getOutput().contains("[a-1.1.jar]"));
    }

    @Test
    void rejectsUnknownConfigurations() {
        String output = TestBuild.in(dir).apply("core:java,dependency-locking",
                "lockedDependencies { configurations = ['runtimeClasspth'] }").fail("help").getOutput();
        assertTrue(output.contains("lockedDependencies.configurations names [runtimeClasspth]"), output);
    }

    @Test
    void staysQuietWithoutJavaPlugin() {
        assertFalse(TestBuild.in(dir).apply("dependency-locking", "").run("help").getOutput().contains("locked"));
    }

    @Test
    void namesTheCommandThatLocksASubproject() {
        TestBuild build = TestBuild.in(dir).file("settings.gradle", "include 'lib'\n").file("build.gradle", "")
                .file("lib/build.gradle", "plugins { id 'java'; id '" + TestBuild.id("dependency-locking") + "' }\n");
        assertTrue(build.run("help").getOutput().contains("'./gradlew :lib:dependencies --write-locks'"));
        build.run(":lib:dependencies", "--write-locks");
        assertFalse(build.run("help").getOutput().contains("No dependency versions are locked"));
    }
}
