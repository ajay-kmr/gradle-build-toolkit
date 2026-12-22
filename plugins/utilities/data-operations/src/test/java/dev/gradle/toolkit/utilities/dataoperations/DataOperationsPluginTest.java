package dev.gradle.toolkit.utilities.dataoperations;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataOperationsPluginTest {
    @TempDir
    Path dir;

    private TestBuild build() {
        return TestBuild.in(dir).apply("data-operations", """
                tasks.register('validate', ValidateData) { sources.from('in') }
                def merge = tasks.register('merge', MergeData) {
                    sources.from(providers.gradleProperty('swap').present ? ['in/b.yaml', 'in/a.json'] : ['in/a.json', 'in/b.yaml'])
                    outputFile = layout.buildDirectory.file('m.yaml')
                }
                tasks.register('toJson', ConvertData) {
                    source = merge.flatMap { it.outputFile }
                    outputFile = layout.buildDirectory.file('m.json')
                }
                tasks.register('format', ConvertData) {
                    source = file('in/a.json')
                    outputFile = layout.buildDirectory.file('a.json')
                }
                """).file("in/a.json", "{\"k\":{\"x\":1,\"z\":1}}").file("in/b.yaml", "k:\n  z: 2\n");
    }

    @Test
    void mergesBothFormatsInOrderAndConverts() {
        TestBuild build = build();
        build.runReusingCache("validate", "toJson", "format");
        assertEquals("k:\n  x: 1\n  z: 2\n", build.read("build/m.yaml"));
        assertEquals("{\n  \"k\" : {\n    \"x\" : 1,\n    \"z\" : 2\n  }\n}\n", build.read("build/m.json"));
        assertEquals("{\n  \"k\" : {\n    \"x\" : 1,\n    \"z\" : 1\n  }\n}\n", build.read("build/a.json"));
        build.run("merge", "-Pswap");
        assertTrue(build.read("build/m.yaml").contains("z: 1"));
    }

    @Test
    void namesFileLineAndColumnOfEveryProblem() {
        String output = build().file("in/a.json", "{\n  bad }").file("in/b.yaml", "a: 1\na: 2\n")
                .file("in/c.txt", "x").fail("validate").getOutput();
        assertTrue(output.contains("a.json at line 2, column ") && output.contains("b.yaml at line 2, column ")
                && output.contains("c.txt has no known format"), output);
    }

    @Test
    void acceptsSeveralYamlDocumentsOnlyForValidation() {
        TestBuild build = build().file("in/b.yaml", "a: 1\n---\na: 2\n");
        build.run("validate");
        assertTrue(build.fail("merge").getOutput().contains("expected one document but found 2"));
    }

    @Test
    void rejectsBooleanWordsUnlessAllowed() {
        TestBuild build = build().file("in/b.yaml", "enabled: no\nnested:\n  flag: On\n");
        for (String task : new String[]{"validate", "merge"}) {
            String output = build.fail(task).getOutput();
            assertTrue(output.contains("b.yaml at line 1, column 10: unquoted 'no'")
                    && output.contains("b.yaml at line 3, column 9: unquoted 'On'"), output);
        }
        build.file("build.gradle", build.read("build.gradle")
                + "tasks.withType(MergeData).configureEach { allowBooleanWords = true }\n"
                + "tasks.register('convert', ConvertData) { source = file('in/b.yaml'); outputFile = file('b.json') }\n");
        assertTrue(build.fail("convert").getOutput().contains("unquoted 'no'"));
        build.run("merge");
        assertTrue(build.read("build/m.yaml").contains("enabled: \"no\""));
        build.file("in/b.yaml", "enabled: false\ncountry: 'no'\n").run("validate", "convert");
    }
}
