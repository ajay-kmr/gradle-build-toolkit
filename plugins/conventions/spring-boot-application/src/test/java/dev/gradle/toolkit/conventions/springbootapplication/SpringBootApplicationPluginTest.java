package dev.gradle.toolkit.conventions.springbootapplication;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.gradle.testkit.runner.BuildResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpringBootApplicationPluginTest {
    @TempDir
    Path dir;

    @Test
    void buildsApplicationWithManagedVersions() {
        TestBuild build = TestBuild.in(dir).apply("spring-boot-application", """
                dependencies {
                    implementation 'org.springframework.boot:spring-boot-starter'
                    testImplementation 'org.springframework.boot:spring-boot-starter-test'
                }
                """).file("src/main/java/demo/App.java", """
                package demo;
                
                import org.springframework.boot.SpringApplication;
                import org.springframework.boot.autoconfigure.SpringBootApplication;
                
                @SpringBootApplication
                public class App {
                    public static void main(String[] args) {
                        SpringApplication.run(App.class, args).close();
                        System.out.println("application ran");
                    }
                }
                """).file("src/test/java/demo/AppTest.java", """
                package demo;
                
                import org.junit.jupiter.api.Test;
                import org.springframework.boot.test.context.SpringBootTest;
                
                @SpringBootTest
                class AppTest {
                    @Test
                    void startsContext() {
                    }
                }
                """);
        BuildResult result = build.runReusingCache("build");
        assertNotNull(result.task(":test"));
        assertTrue(Files.exists(dir.resolve("build/libs/consumer.jar")));
        assertTrue(build.run("bootRun").getOutput().contains("application ran"));
    }

    @Test
    void leavesTheJunitVersionToSpringBoot() {
        String output = TestBuild.in(dir).apply("spring-boot-application", "")
                .run("dependencyInsight", "--dependency", "org.junit.jupiter:junit-jupiter",
                        "--configuration", "testRuntimeClasspath").getOutput();
        assertTrue(output.contains("org.junit.jupiter:junit-jupiter:"), output);
        assertFalse(output.contains("5.11.4"), output);
    }
}
