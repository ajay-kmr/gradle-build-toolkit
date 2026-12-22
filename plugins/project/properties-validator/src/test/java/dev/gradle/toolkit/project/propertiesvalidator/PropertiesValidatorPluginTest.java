package dev.gradle.toolkit.project.propertiesvalidator;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PropertiesValidatorPluginTest {
    @TempDir
    Path dir;

    private TestBuild build(String content) {
        return TestBuild.in(dir).apply("properties-validator,core:base", """
                propertiesValidator {
                    sources.from('app.properties')
                    requiredKeys = ['a', 'b', 'port']
                    valuePatterns = [port: '\\\\d+']
                }
                """).file("app.properties", content);
    }

    @Test
    void runsInCheck() {
        assertNotNull(build("a=1\nb=2\nport=80\n").runReusingCache("check").task(":validateProperties"));
    }

    @Test
    void reportsEveryViolationWithoutValues() {
        String output = build("port=s3cret\n").fail("validateProperties").getOutput();
        assertTrue(output.contains("'a'") && output.contains("'b'") && output.contains("'port' does not match"), output);
        assertTrue(output.contains("app.properties"));
        assertFalse(output.contains("s3cret"));
    }

    @Test
    void rejectsRulesWithoutFiles() {
        for (String rule : new String[]{"requiredKeys = ['a']", "valuePatterns = [a: 'b']",
                "requiredKeys = ['a']; sources.from(fileTree('missing'))"}) {
            String output = TestBuild.in(dir).apply("properties-validator,core:base",
                    "propertiesValidator { " + rule + " }").fail("check").getOutput();
            assertTrue(output.contains("Add files to propertiesValidator.sources"), output);
        }
        TestBuild.in(dir).apply("properties-validator,core:base", "").run("check");
    }
}
