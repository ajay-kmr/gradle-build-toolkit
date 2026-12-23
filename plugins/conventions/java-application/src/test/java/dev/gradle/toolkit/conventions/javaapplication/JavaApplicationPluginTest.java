package dev.gradle.toolkit.conventions.javaapplication;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.gradle.testkit.runner.BuildResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JavaApplicationPluginTest {
    @TempDir
    Path dir;

    @Test
    void buildsTestsChecksAndPackages() {
        TestBuild build = TestBuild.in(dir).apply("java-application", "application { mainClass = 'demo.Demo' }").javaSources();
        BuildResult result = build.runReusingCache("build");
        for (String task : new String[]{"test", "checkstyleMain", "pmdMain", "jacocoTestReport", "distZip"}) {
            assertNotNull(result.task(":" + task), task);
        }
        assertTrue(Files.exists(dir.resolve("build/distributions/consumer.zip")));
        assertTrue(build.run("run").getOutput().contains("demo 1"));
    }

    @Test
    void letsConsumerDefineAliases() {
        TestBuild build = TestBuild.in(dir).apply("java-application", "taskAliases { alias 'install', 'build' }").javaSources();
        assertNotNull(build.run("install").task(":build"));
        build.apply("java-application", "");
        assertFalse(build.run("tasks", "--all").getOutput().contains("Alias for"));
    }

    @Test
    void letsConsumerOverrideDefaults() {
        TestBuild build = TestBuild.in(dir).apply("java-application",
                "application { mainClass = 'demo.Demo' }\ntestCoverage { minimumLineCoverage = 0.99 }").javaSources();
        assertTrue(build.fail("check").getOutput().contains("lines covered ratio"));
    }

    @Test
    void keepsLocalConfigurationOutOfArchives() throws IOException {
        TestBuild build = TestBuild.in(dir).apply("java-application,core:war", """
                application { mainClass = 'demo.Demo' }
                java { withSourcesJar() }
                jar { metaInf { from 'src/main/resources' } }
                tasks.register('unpackTar', Copy) { from tarTree(distTar.archiveFile); into 'build/tar' }
                """).javaSources();
        for (String directory : new String[]{"src/main/resources", "src/main/resources/config", "src/main/webapp", "src/dist"}) {
            for (String name : new String[]{"application-local.yml", "application-local.yaml",
                    "application-local.properties", "application.yml"}) {
                build.file(directory + "/" + name, "a: b");
            }
        }
        build.runReusingCache("jar", "sourcesJar", "war", "distZip", "distTar", "unpackTar");
        for (String archive : new String[]{"libs/consumer.jar", "libs/consumer-sources.jar", "libs/consumer.war",
                "distributions/consumer.zip"}) {
            try (ZipFile zip = new ZipFile(dir.resolve("build/" + archive).toFile())) {
                List<String> names = zip.stream().map(ZipEntry::getName).toList();
                assertTrue(names.stream().noneMatch(name -> name.contains("application-local")), archive + names);
                assertTrue(names.stream().anyMatch(name -> name.endsWith("application.yml")), archive + names);
            }
        }
        assertTrue(Files.exists(dir.resolve("build/tar/consumer/application.yml")));
        assertFalse(Files.exists(dir.resolve("build/tar/consumer/application-local.yml")));
        // Running and testing the project use this directory.
        assertTrue(Files.exists(dir.resolve("build/resources/main/application-local.yml")));
    }
}
