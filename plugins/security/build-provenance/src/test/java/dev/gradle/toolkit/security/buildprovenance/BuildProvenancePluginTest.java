package dev.gradle.toolkit.security.buildprovenance;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuildProvenancePluginTest {
    @TempDir
    Path dir;

    private static final String FILE = "build/provenance/provenance.intoto.json";

    @Test
    void omitsUnknownSourceAndStatesUnsigned() {
        TestBuild build = TestBuild.in(dir).apply("core:java,build-provenance", "");
        build.runReusingCache("generateProvenance");
        String text = build.read(FILE);
        assertTrue(text.contains("\"_type\" : \"https://in-toto.io/Statement/v1\"") && text.contains("consumer.jar")
                && text.contains("\"sha256\"") && text.contains("\"signed\" : false") && text.contains("builder:local"), text);
        assertFalse(text.contains("resolvedDependencies"));
    }

    @Test
    void recordsSourceWithoutCredentials() {
        TestBuild build = TestBuild.in(dir).apply("core:java,build-provenance", "").gitRepository("x")
                .git("remote", "add", "origin", "https://u:s3cret@example.com/r.git");
        build.run("generateProvenance");
        String text = build.read(FILE);
        assertTrue(text.contains("git+https://example.com/r.git") && text.contains("\"gitCommit\"")
                && text.contains("\"uncommittedChanges\" : false"), text);
        assertFalse(text.contains("s3cret"));
    }
}
