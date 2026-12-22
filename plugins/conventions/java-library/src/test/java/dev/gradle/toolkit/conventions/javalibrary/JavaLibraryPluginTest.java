package dev.gradle.toolkit.conventions.javalibrary;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.gradle.testkit.runner.BuildResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JavaLibraryPluginTest {
    private static final String DEPLOY = "group = 'g'\nversion = '1'\n"
            + "taskAliases { alias 'deploy', 'build', 'publish' }\n";

    @TempDir
    Path dir;

    @Test
    void buildsAndPublishes() {
        TestBuild build = TestBuild.in(dir).apply("java-library", "group = 'g'\nversion = '1'").javaSources();
        BuildResult result = build.runReusingCache("build", "publishToMavenLocal", "-Dmaven.repo.local=" + dir.resolve("m2"));
        for (String task : new String[]{"test", "checkstyleMain", "pmdMain", "jacocoTestReport"}) {
            assertNotNull(result.task(":" + task), task);
        }
        for (String file : new String[]{"consumer-1.jar", "consumer-1-sources.jar", "consumer-1.pom"}) {
            assertTrue(Files.exists(dir.resolve("m2/g/consumer/1/" + file)), file);
        }
    }

    @Test
    void deploysToTheConfiguredRepository() {
        TestBuild build = TestBuild.in(dir).apply("java-library", DEPLOY
                + "mavenPublishing { repositoryUrl = uri('repo').toString() }").javaSources();
        BuildResult result = build.run("deploy");
        assertNotNull(result.task(":test"));
        assertTrue(Files.exists(dir.resolve("repo/g/consumer/1/consumer-1.jar")));
        build.apply("java-library", DEPLOY);
        assertTrue(build.fail("deploy").getOutput().contains("Set mavenPublishing.repositoryUrl"));
        build.run("deploy", "-PmavenRepositoryUrl=" + dir.resolve("other").toUri());
    }
}
