package dev.gradle.toolkit.security.artifactsigning;

import dev.gradle.toolkit.testsupport.TestBuild;
import dev.gradle.toolkit.testsupport.TestSigningKey;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class ArtifactSigningPluginTest {
    @TempDir
    Path dir;
    @TempDir
    Path keys;

    private TestBuild build() {
        return TestBuild.in(dir).apply("artifact-signing,core:java-library,core:maven-publish", """
                group = 'g'
                version = '1'
                artifactSigning { enabled = providers.gradleProperty('sign').present }
                publishing {
                    publications { lib(MavenPublication) { from components.java } }
                    repositories { maven { url = layout.buildDirectory.dir('repo') } }
                }
                """).file("src/main/java/demo/A.java", "package demo; class A { }");
    }

    @Test
    void neitherSignsNorNeedsKeyByDefault() {
        TestBuild build = build();
        build.runReusingCache("publish");
        assertFalse(Files.exists(dir.resolve("build/repo/g/consumer/1/consumer-1.jar.asc")));
    }

    @Test
    void namesPropertiesWhenKeyIsMissing() {
        TestBuild build = build();
        assertTrue(build.fail("publish", "-Psign").getOutput().contains("signingKey and signingPassword"));
        build.run("assemble", "-Psign");
    }

    @Test
    void createsValidSignature() throws Exception {
        assumeTrue(TestSigningKey.isSupported(), "gpg is needed to create a key and verify the signature");
        try (TestSigningKey key = TestSigningKey.create(keys)) {
            TestBuild build = build().env("ORG_GRADLE_PROJECT_signingKey", key.armoredPrivateKey());
            assertFalse(build.run("publish", "-Psign").getOutput().contains("PRIVATE KEY"));
            Path jar = dir.resolve("build/repo/g/consumer/1/consumer-1.jar");
            assertTrue(key.verifies(jar, Path.of(jar + ".asc")));
        }
    }

    @Test
    void needsAPublishingPluginWhenEnabled() {
        TestBuild build = TestBuild.in(dir).apply("artifact-signing,core:java", "artifactSigning { enabled = true }");
        assertTrue(build.fail("build").getOutput().contains("publishes nothing that could be signed"));
        build.apply("artifact-signing,core:java", "").run("build");
    }
}
