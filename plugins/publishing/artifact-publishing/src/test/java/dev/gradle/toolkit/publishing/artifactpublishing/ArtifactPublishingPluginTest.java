package dev.gradle.toolkit.publishing.artifactpublishing;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ArtifactPublishingPluginTest {
    @TempDir
    Path dir;

    @Test
    void publishesStaticAndGeneratedFiles() {
        TestBuild build = TestBuild.in(dir).file("config.yaml", "a: 1").file("docs/a.txt", "a")
                .apply("core:base,artifact-publishing", """
                        group = 'g'
                        version = '1'
                        mavenPublishing { repositoryUrl = file('repo').toURI().toString() }
                        def zipDocs = tasks.register('docsZip', Zip) { from 'docs' }
                        artifactPublishing {
                            files {
                                config { file = project.file('config.yaml') }
                                docs { file = zipDocs.flatMap { it.archiveFile }; classifier = 'manual' }
                            }
                        }
                        """);
        build.runReusingCache("publish");
        assertTrue(Files.exists(dir.resolve("repo/g/consumer/1/consumer-1-config.yaml")));
        assertTrue(Files.exists(dir.resolve("repo/g/consumer/1/consumer-1-manual.zip")));
    }

    @Test
    void namesBothFilesOnConflict() {
        TestBuild build = TestBuild.in(dir).apply("artifact-publishing", """
                artifactPublishing { files {
                    one { file = project.file('a.txt'); classifier = 'x' }
                    two { file = project.file('b.txt'); classifier = 'x' }
                } }
                """);
        assertTrue(build.fail("help").getOutput().contains("'one' and 'two' both use classifier 'x'"));
    }
}
