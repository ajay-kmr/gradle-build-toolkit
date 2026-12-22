package dev.gradle.toolkit.project.propertiesextractor;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PropertiesExtractorPluginTest {
    @TempDir
    Path dir;

    @Test
    void selectsMergesAndMasks() {
        TestBuild build = TestBuild.in(dir).apply("properties-extractor", """
                        propertiesExtractor {
                            sources.from('a.properties', 'b.properties')
                            includes = ['db.*']
                            excludes = ['*.internal']
                            if (providers.gradleProperty('json').present) { format = 'JSON' }
                        }
                        """).file("a.properties", "db.url=old\ndb.password=hunter2\ndb.internal=x\nother=1\n")
                .file("b.properties", "db.url=new\n");
        build.runReusingCache("extractProperties");
        assertEquals("db.password=********\ndb.url=new\n", build.read("build/extracted/extracted.properties"));
        build.run("extractProperties", "-Pjson");
        assertEquals("{\n  \"db.password\" : \"********\",\n  \"db.url\" : \"new\"\n}\n",
                build.read("build/extracted/extracted.json"));
    }
}
