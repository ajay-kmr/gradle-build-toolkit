package dev.gradle.toolkit.testing.testfixtures;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TestFixturesPluginTest {
    @TempDir
    Path dir;

    @Test
    void sharesFixturesWithTestsButNotConsumers() {
        TestBuild build = TestBuild.in(dir).apply("test-fixtures,core:java-library,core:maven-publish", """
                        group = 'g'
                        version = '1'
                        testing { suites { test { useJUnitJupiter('5.11.4') } } }
                        testFixtures { publish = providers.gradleProperty('withFixtures').present }
                        publishing {
                            publications { lib(MavenPublication) { from components.java } }
                            repositories { maven { url = layout.buildDirectory.dir('repo') } }
                        }
                        """).javaSources()
                .file("src/testFixtures/java/demo/Fixture.java", "package demo; public class Fixture { public int two() { return 2; } }")
                .file("src/test/java/demo/FixtureTest.java", """
                        package demo;
                        
                        class FixtureTest {
                            @org.junit.jupiter.api.Test
                            void usesFixture() {
                                org.junit.jupiter.api.Assertions.assertEquals(2, new Fixture().two());
                            }
                        }
                        """);
        build.runReusingCache("test", "publish");
        assertFalse(build.read("build/repo/g/consumer/1/consumer-1.module").contains("test-fixtures"));
        assertFalse(Files.exists(dir.resolve("build/repo/g/consumer/1/consumer-1-test-fixtures.jar")));
        build.run("publish", "-PwithFixtures");
        assertTrue(Files.exists(dir.resolve("build/repo/g/consumer/1/consumer-1-test-fixtures.jar")));
    }

    @Test
    void warnsWithoutItsPrerequisite() {
        String warning = "test-fixtures has no effect in root project 'consumer', "
                + "because it has no Java plugin.";
        String output = TestBuild.in(dir).apply("test-fixtures", "").run("help").getOutput();
        assertTrue(output.contains(warning), output);
        output = TestBuild.in(dir).apply("test-fixtures", "afterEvaluate { apply plugin: 'java' }")
                .run("help").getOutput();
        assertFalse(output.contains("test-fixtures has no effect"), output);
    }
}
