package dev.gradle.toolkit.conventions.springbootlibrary;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.gradle.testkit.runner.BuildResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpringBootLibraryPluginTest {
    @TempDir
    Path dir;

    @Test
    void buildsPlainJarWithManagedVersions() {
        TestBuild build = TestBuild.in(dir).apply("spring-boot-library", """
                group = 'g'
                version = '1'
                dependencies { implementation 'org.springframework:spring-context' }
                println "no image: ${ext['dev.gradle.toolkit.noContainerImage']}"
                """).javaSources().file("src/main/java/demo/Config.java", """
                package demo;
                
                import org.springframework.context.annotation.Configuration;
                
                /** Configuration. */
                @Configuration
                public class Config {
                }
                """);
        assertTrue(build.run("help").getOutput().contains("no image: it is a Spring Boot library"));
        BuildResult result = build.runReusingCache("build", "generatePomFileForMavenPublication");
        assertNull(result.task(":bootJar"));
        assertEquals("[consumer-1-javadoc.jar, consumer-1-sources.jar, consumer-1.jar]",
                java.util.Arrays.stream(dir.resolve("build/libs").toFile().list()).sorted().toList().toString());
        assertTrue(build.read("build/publications/maven/pom-default.xml").contains("spring-boot-dependencies"));
    }

    @Test
    void leavesTheJunitVersionToSpringBoot() {
        String output = TestBuild.in(dir).apply("spring-boot-library", "")
                .run("dependencyInsight", "--dependency", "org.junit.jupiter:junit-jupiter",
                        "--configuration", "testRuntimeClasspath").getOutput();
        assertTrue(output.contains("org.junit.jupiter:junit-jupiter:"), output);
        assertFalse(output.contains("5.11.4"), output);
    }
}
