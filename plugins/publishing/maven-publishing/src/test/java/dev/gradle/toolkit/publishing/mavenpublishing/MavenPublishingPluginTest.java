package dev.gradle.toolkit.publishing.mavenpublishing;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.TaskOutcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MavenPublishingPluginTest {
    @TempDir
    Path dir;

    private TestBuild build(String configuration) {
        return TestBuild.in(dir).apply("core:java-library,maven-publishing",
                        "group = 'g'\nversion = providers.gradleProperty('v').getOrElse('1')\n" + configuration)
                .file("src/main/java/demo/A.java", "package demo; public class A { }");
    }

    @Test
    void publishesLocallyWithoutRepository() {
        TestBuild build = build("");
        String output = build.runReusingCache("publishToMavenLocal", "-Dmaven.repo.local=" + dir.resolve("m2")).getOutput();
        assertTrue(output.contains("publishMavenPublicationToMavenLocal"), output);
        for (String file : new String[]{"consumer-1.jar", "consumer-1-sources.jar", "consumer-1-javadoc.jar", "consumer-1.pom"}) {
            assertTrue(Files.exists(dir.resolve("m2/g/consumer/1/" + file)), file);
        }
        assertFalse(build.run("tasks", "--all").getOutput().contains("ToInternalRepository"));
    }

    @Test
    void publishesAGradlePluginOnce() {
        for (String plugins : new String[]{"maven-publishing,core:java-gradle-plugin", "core:java-gradle-plugin,maven-publishing"}) {
            TestBuild build = TestBuild.in(dir).apply(plugins, """
                    group = 'g'
                    version = '1'
                    gradlePlugin { plugins { demo { id = 'g.demo'; implementationClass = 'demo.A' } } }
                    mavenPublishing { repositoryUrl = file('rel').toURI().toString() }
                    """).file("src/main/java/demo/A.java", "package demo; public class A implements "
                    + "org.gradle.api.Plugin<org.gradle.api.Project> { public void apply(org.gradle.api.Project p) { } }");
            BuildResult result = build.runReusingCache("publish");
            assertFalse(build.run("publish", "--rerun-tasks").getOutput().contains("Multiple publications"));
            assertEquals(TaskOutcome.SUCCESS, result.task(":publishMavenPublicationToInternalRepository").getOutcome());
            assertEquals(TaskOutcome.SKIPPED, result.task(":publishPluginMavenPublicationToInternalRepository").getOutcome());
            assertTrue(Files.exists(dir.resolve("rel/g/consumer/1/consumer-1.jar")));
            assertTrue(build.read("rel/g/demo/g.demo.gradle.plugin/1/g.demo.gradle.plugin-1.pom")
                    .contains("<artifactId>consumer</artifactId>"));
        }
    }

    @Test
    void choosesRepositoryByVersion() {
        TestBuild build = build("mavenPublishing { repositoryUrl = file('rel').toURI().toString()\n"
                + "snapshotRepositoryUrl = file('snap').toURI().toString() }");
        build.run("publish");
        build.run("publish", "-Pv=2-SNAPSHOT");
        assertTrue(Files.exists(dir.resolve("rel/g/consumer/1/consumer-1.jar")));
        assertTrue(Files.exists(dir.resolve("snap/g/consumer/2-SNAPSHOT")));
        assertFalse(Files.exists(dir.resolve("rel/g/consumer/2-SNAPSHOT")));
    }

    @Test
    void describesProjectInPom() {
        TestBuild build = build("""
                description = 'Does things'
                mavenPublishing {
                    includeJavadoc = false
                    repositoryUrl = file('rel').toURI().toString()
                    licenseName = 'Apache-2.0'
                    licenseUrl = 'https://www.apache.org/licenses/LICENSE-2.0'
                    developers {
                        ada { fullName = 'Ada Lovelace'; email = 'ada@example.com' }
                        alan { }
                    }
                }
                """);
        build.runReusingCache("publish", "-PpomScmUrl=https://git.example.com/team/lib");
        String pom = build.read("rel/g/consumer/1/consumer-1.pom").replaceAll(">\\s+<", "><");
        assertTrue(pom.contains("<name>consumer</name><description>Does things</description>"
                + "<url>https://git.example.com/team/lib</url>"), pom);
        assertTrue(pom.contains("<license><name>Apache-2.0</name>"
                + "<url>https://www.apache.org/licenses/LICENSE-2.0</url></license>"), pom);
        assertTrue(pom.contains("<developer><id>ada</id><name>Ada Lovelace</name><email>ada@example.com</email></developer>"
                + "<developer><id>alan</id><name>alan</name></developer>"), pom);
        assertTrue(pom.contains("<connection>scm:git:https://git.example.com/team/lib</connection>"), pom);
        assertFalse(Files.exists(dir.resolve("rel/g/consumer/1/consumer-1-javadoc.jar")));
    }

    @Test
    void omitsUnknownDetailsAndKeepsConsumerPom() {
        TestBuild build = build("publishing { publications { maven { pom { name = 'Own name' } } } }");
        build.run("generatePomFileForMavenPublication");
        String pom = build.read("build/publications/maven/pom-default.xml");
        assertTrue(pom.contains("<name>Own name</name>"), pom);
        assertFalse(pom.contains("<license") || pom.contains("<developer") || pom.contains("<scm") || pom.contains("<url"), pom);
    }

    @Test
    void namesMissingCredentials() {
        TestBuild build = build("mavenPublishing { repositoryUrl = 'https://repo.invalid/maven' }");
        build.run("assemble");
        assertTrue(build.fail("publish").getOutput().contains("internalUsername"));
    }

    @Test
    void publishesNoLocalConfiguration() throws IOException {
        build("mavenPublishing { repositoryUrl = file('rel').toURI().toString() }")
                .file("src/main/resources/application.yml", "a: b")
                .file("src/main/resources/application-local.yml", "a: b").run("publish");
        for (String file : new String[]{"consumer-1.jar", "consumer-1-sources.jar"}) {
            try (ZipFile zip = new ZipFile(dir.resolve("rel/g/consumer/1/" + file).toFile())) {
                assertNotNull(zip.getEntry("application.yml"), file);
                assertNull(zip.getEntry("application-local.yml"), file);
            }
        }
    }
}
