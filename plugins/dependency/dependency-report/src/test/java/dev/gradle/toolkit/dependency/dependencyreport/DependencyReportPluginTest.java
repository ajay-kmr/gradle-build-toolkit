package dev.gradle.toolkit.dependency.dependencyreport;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DependencyReportPluginTest {
    @TempDir
    Path dir;

    @Test
    void reportsSortedComponents() {
        TestBuild build = TestBuild.in(dir).apply("core:java,dependency-report", """
                repositories { maven { url = 'repo' } }
                dependencies { implementation 'g:b:1'; runtimeOnly 'g:c:1' }
                dependencyReport { configurations = ['runtimeClasspath'] }
                """).mavenModule("g:a:2").mavenModule("g:b:1", "g:a:2").mavenModule("g:c:1");
        build.runReusingCache("dependencyReportJson");
        String first = build.read("build/reports/dependencies/dependencies.json");
        assertTrue(first.replaceAll("\\s", "").equals("{\"runtimeClasspath\":["
                + "{\"group\":\"g\",\"name\":\"a\",\"version\":\"2\",\"direct\":false},"
                + "{\"group\":\"g\",\"name\":\"b\",\"version\":\"1\",\"direct\":true},"
                + "{\"group\":\"g\",\"name\":\"c\",\"version\":\"1\",\"direct\":true}]}"), first);
        build.run("dependencyReportJson", "--rerun-tasks");
        assertEquals(first, build.read("build/reports/dependencies/dependencies.json"));
    }
}
