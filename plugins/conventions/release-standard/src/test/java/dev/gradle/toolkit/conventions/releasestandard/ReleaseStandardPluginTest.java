package dev.gradle.toolkit.conventions.releasestandard;

import dev.gradle.toolkit.testsupport.TestBuild;
import dev.gradle.toolkit.testsupport.TestSigningKey;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class ReleaseStandardPluginTest {
    private static final String[] FILES = {"consumer-1.jar", "consumer-1-sources.jar", "consumer-1-javadoc.jar",
            "consumer-1.pom", "consumer-1-cyclonedx.json", "consumer-1-provenance.json"};

    @TempDir
    Path dir;
    @TempDir
    Path keys;

    private TestBuild build() {
        return TestBuild.in(dir).apply("release-standard,core:java-library", """
                group = 'g'
                version = '1'
                testing { suites { test { useJUnitJupiter('5.11.4') } } }
                mavenPublishing { repositoryUrl = file('repo').toURI().toString() }
                artifactSigning { enabled = providers.gradleProperty('sign').present }
                """).javaSources();
    }

    private Path published(String name) {
        return dir.resolve("repo/g/consumer/1/" + name);
    }

    @Test
    void preparesWithoutPublishing() {
        TestBuild build = build();
        assertTrue(build.runReusingCache("prepareRelease").task(":test") != null);
        assertTrue(Files.exists(dir.resolve("build/reports/sbom/bom.json")));
        assertFalse(Files.exists(dir.resolve("repo")));
    }

    @Test
    void publishesSbomAndProvenanceWithTheJar() {
        TestBuild build = build();
        build.runReusingCache("publish");
        for (String file : FILES) {
            assertTrue(Files.exists(published(file)), file);
            assertFalse(Files.exists(published(file + ".asc")), file);
        }
        String provenance = build.read("repo/g/consumer/1/consumer-1-provenance.json");
        assertTrue(provenance.contains("consumer-1.jar") && provenance.contains("\"signed\" : false"), provenance);
        assertTrue(build.read("repo/g/consumer/1/consumer-1-cyclonedx.json").contains("CycloneDX"));
    }

    @Test
    void signsEveryPublishedFileWhenEnabled() throws Exception {
        assertTrue(build().fail("publish", "-Psign").getOutput().contains("signingKey and signingPassword"));
        assumeTrue(TestSigningKey.isSupported(), "gpg is needed to create a key and verify signatures");
        try (TestSigningKey key = TestSigningKey.create(keys)) {
            build().env("ORG_GRADLE_PROJECT_signingKey", key.armoredPrivateKey()).run("publish", "-Psign");
            for (String file : FILES) {
                assertTrue(key.verifies(published(file), published(file + ".asc")), file);
            }
        }
    }

    @Test
    void signsAGradlePlugin() throws Exception {
        assumeTrue(TestSigningKey.isSupported(), "gpg is needed to create a key and verify signatures");
        TestBuild build = build();
        build.file("build.gradle", build.read("build.gradle").replace("id 'java-library'", "id 'java-gradle-plugin'")
                + "gradlePlugin { plugins { demo { id = 'g.demo'; implementationClass = 'demo.Demo' } } }\n");
        try (TestSigningKey key = TestSigningKey.create(keys)) {
            build.env("ORG_GRADLE_PROJECT_signingKey", key.armoredPrivateKey()).run("publish", "-Psign");
            for (String file : FILES) {
                assertTrue(key.verifies(published(file), published(file + ".asc")), file);
            }
        }
    }

    @Test
    void warnsWithoutItsPrerequisite() {
        String warning = "release-standard sets up nothing to publish in root project 'consumer', "
                + "because it has no Java plugin.";
        String output = TestBuild.in(dir).apply("release-standard", "").run("help").getOutput();
        assertTrue(output.contains(warning), output);
        output = TestBuild.in(dir).apply("release-standard", "afterEvaluate { apply plugin: 'java' }")
                .run("help").getOutput();
        assertFalse(output.contains("release-standard sets up nothing"), output);
    }
}
