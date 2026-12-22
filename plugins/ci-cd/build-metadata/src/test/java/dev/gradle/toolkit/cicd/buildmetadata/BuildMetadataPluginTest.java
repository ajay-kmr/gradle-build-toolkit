package dev.gradle.toolkit.cicd.buildmetadata;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.gradle.testkit.runner.TaskOutcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuildMetadataPluginTest {
    @TempDir
    Path dir;

    private TestBuild build(String plugins, String configuration) {
        // The coordinates follow the block, to show that they are read late.
        return TestBuild.in(dir).apply(plugins, "buildMetadata {\n" + configuration
                + "\n}\ngroup = 'g'\nversion = '1.2'\ndescription = 'D'");
    }

    @Test
    void describesProjectWithoutBuildingArchives() {
        TestBuild build = build("build-metadata,core:java", "attributes.put('owner', 'team-a')");
        assertNull(build.runReusingCache("generateProjectMetadata").task(":jar"));
        assertEquals("""
                {
                  "group" : "g",
                  "name" : "consumer",
                  "version" : "1.2",
                  "description" : "D",
                  "attributes" : {
                    "owner" : "team-a"
                  }
                }
                """, build.read("build/metadata/project.json"));
    }

    @Test
    void recordsBuildTimeOnlyWhenAsked() {
        TestBuild build = build("build-metadata", "build { includeTime = providers.gradleProperty('time').present }");
        assertEquals(TaskOutcome.UP_TO_DATE,
                build.runReusingCache("generateBuildInfo").task(":generateBuildInfo").getOutcome());
        String text = build.read("build/metadata/build.json");
        assertTrue(text.contains("\"version\" : \"1.2\"") && text.contains("\"gradle\" : {")
                && text.contains("\"vendor\" : "), text);
        assertFalse(text.contains("\"time\""), text);
        build.run("generateBuildInfo", "-Ptime");
        assertEquals(TaskOutcome.SUCCESS,
                build.run("generateBuildInfo", "-Ptime").task(":generateBuildInfo").getOutcome());
        assertTrue(build.read("build/metadata/build.json").contains("\"time\" : \"20"));
    }

    @Test
    void describesDeploymentAndNeedsEnvironment() {
        TestBuild build = build("build-metadata", "deployment { attributes = [region: 'eu'] }");
        assertTrue(build.fail("generateDeploymentMetadata").getOutput()
                .contains("buildMetadata.deployment.environment"));
        build.runReusingCache("generateDeploymentMetadata", "-PdeploymentEnvironment=prod");
        String text = build.read("build/metadata/deployment.json");
        assertTrue(text.contains("\"version\" : \"1.2\"") && text.contains("\"environment\" : \"prod\"")
                && text.contains("\"region\" : \"eu\""), text);
    }

    @Test
    void sharesAttributesAndLetsOneFileOverrideThem() {
        TestBuild build = build("build-metadata", """
                attributes = [owner: 'team-a', tier: 'all']
                outputDirectory = layout.buildDirectory.dir('facts')
                build { attributes.put('tier', 'build') }
                deployment { environment = 'qa'; attributes.put('tier', 'deployment') }
                """);
        build.run("generateProjectMetadata", "generateBuildInfo", "generateDeploymentMetadata");
        for (String[] expected : new String[][]{{"project", "all"}, {"build", "build"}, {"deployment", "deployment"}}) {
            String text = build.read("build/facts/" + expected[0] + ".json");
            assertTrue(text.contains("\"owner\" : \"team-a\"")
                    && text.contains("\"tier\" : \"" + expected[1] + "\""), text);
        }
    }

    @Test
    void recordsVerifiableChecksums() throws Exception {
        TestBuild build = build("build-metadata,core:java", "").javaSources();
        build.file("build.gradle", build.read("build.gradle") + "java { withSourcesJar() }\n");
        build.runReusingCache("generateArtifactMetadata");
        String text = build.read("build/metadata/artifacts.json");
        byte[] jar = Files.readAllBytes(dir.resolve("build/libs/consumer-1.2.jar"));
        String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(jar));
        assertTrue(text.contains("\"name\" : \"consumer-1.2.jar\",\n      \"size\" : " + jar.length
                + ",\n      \"sha256\" : \"" + hash + "\""), text);
        assertEquals(2, text.split("\"sha256\"").length - 1);
    }

    @Test
    void describesOnlyChosenArtifacts() {
        TestBuild build = build("build-metadata,core:java", "artifacts { files.setFrom('notes.txt') }").file("notes.txt", "n");
        assertNull(build.run("generateArtifactMetadata").task(":jar"));
        assertTrue(build.read("build/metadata/artifacts.json").contains("notes.txt"));
    }
}
