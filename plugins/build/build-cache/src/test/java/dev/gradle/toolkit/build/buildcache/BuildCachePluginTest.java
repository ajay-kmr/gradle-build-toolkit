package dev.gradle.toolkit.build.buildcache;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuildCachePluginTest {
    @TempDir
    Path dir;

    private TestBuild build(String configuration) {
        return TestBuild.in(dir).file("settings.gradle", """
                plugins { id '%s' }
                toolkitBuildCache { %s }
                gradle.projectsLoaded {
                    def remote = settings.buildCache.remote
                    println "remote=${remote?.url} push=${remote?.push} user=${remote?.credentials?.username}"
                }
                """.formatted(TestBuild.id("build-cache"), configuration)).file("build.gradle", "");
    }

    @Test
    void usesLocalDirectoryWithoutRemote() {
        TestBuild build = build("localDirectory = file('cache')").apply("core:java", "").javaSources();
        assertTrue(build.run("classes", "--build-cache").getOutput().contains("remote=null"));
        assertTrue(dir.resolve("cache").toFile().isDirectory());
        build.runReusingCache("classes", "--build-cache");
    }

    @Test
    void pushesOnlyFromCiWhenAsked() {
        TestBuild build = build("remoteUrl = 'https://cache.invalid/'; pushFromCi = true");
        assertTrue(build.run("help").getOutput().contains("remote=https://cache.invalid/ push=false user=null"));
        build.env("CI", "true").env("BUILD_CACHE_USERNAME", "u").env("BUILD_CACHE_PASSWORD", "s3cret");
        String output = build.run("help", "--info").getOutput();
        assertTrue(output.contains("push=true user=u"), output);
        assertFalse(output.contains("s3cret"));
        build("remoteUrl = 'https://cache.invalid/'");
        assertTrue(build.run("help").getOutput().contains("push=false"));
    }
}
