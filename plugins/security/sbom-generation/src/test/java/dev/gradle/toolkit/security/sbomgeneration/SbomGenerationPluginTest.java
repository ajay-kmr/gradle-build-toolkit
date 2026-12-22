package dev.gradle.toolkit.security.sbomgeneration;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SbomGenerationPluginTest {
    @TempDir
    Path dir;

    @Test
    void listsRuntimeDependenciesOnly() {
        TestBuild build = TestBuild.in(dir).apply("core:java,sbom-generation", """
                group = 'com.example'
                version = '1'
                repositories { maven { url = 'repo' } }
                dependencies { implementation 'g:direct:1.5'; testImplementation 'g:tests:3' }
                """).mavenModule("g:direct:1.5", "g:transitive:2").mavenModule("g:transitive:2").mavenModule("g:tests:3");
        build.runReusingCache("generateSbom");
        String bom = build.read("build/reports/sbom/bom.json");
        assertTrue(bom.contains("pkg:maven/g/direct@1.5") && bom.contains("pkg:maven/g/transitive@2"), bom);
        assertTrue(bom.contains("\"CycloneDX\""));
        assertFalse(bom.contains("g/tests"));
    }
}
