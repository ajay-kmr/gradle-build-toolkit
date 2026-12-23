package dev.gradle.toolkit.conventions.springbootapplication;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.gradle.testkit.runner.BuildResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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

    @Test
    void usesLocalConfigurationWithoutPackingIt() throws IOException {
        TestBuild build = TestBuild.in(dir).apply("spring-boot-application,core:war", """
                        dependencies { implementation 'org.springframework.boot:spring-boot-starter' }
                        """).file("src/main/resources/application.yml", "demo: packed")
                .file("src/main/resources/application-local.yml", "demo: from-my-machine")
                .file("src/main/java/demo/App.java", """
                        package demo;
                        
                        import org.springframework.boot.SpringApplication;
                        import org.springframework.boot.autoconfigure.SpringBootApplication;
                        
                        @SpringBootApplication
                        public class App {
                            public static void main(String[] args) {
                                var context = SpringApplication.run(App.class, args);
                                System.out.println("demo=" + context.getEnvironment().getProperty("demo"));
                                context.close();
                            }
                        }
                        """);
        build.run("bootJar", "bootWar");
        for (String archive : new String[]{"consumer.jar", "consumer.war"}) {
            try (JarFile jar = new JarFile(dir.resolve("build/libs/" + archive).toFile())) {
                List<String> names = jar.stream().map(JarEntry::getName).toList();
                assertTrue(names.stream().noneMatch(name -> name.contains("application-local")), archive + names);
                assertTrue(names.stream().anyMatch(name -> name.endsWith("classes/application.yml")), archive + names);
            }
        }
        assertTrue(build.run("bootRun", "--args=--spring.profiles.active=local").getOutput()
                .contains("demo=from-my-machine"));
        assertTrue(build.run("bootRun").getOutput().contains("demo=packed"));

        String output = build.run("bootJar", "bootWar", "-PincludeLocalConfiguration=true").getOutput();
        assertEquals(2, output.split("includeLocalConfiguration is true", -1).length, output);
        for (String entry : new String[]{"consumer.jar!BOOT-INF", "consumer.war!WEB-INF"}) {
            String[] parts = entry.split("!");
            try (JarFile jar = new JarFile(dir.resolve("build/libs/" + parts[0]).toFile())) {
                assertNotNull(jar.getEntry(parts[1] + "/classes/application-local.yml"), entry);
            }
        }
        // The next build without the property replaces them.
        build.run("bootJar", "-PincludeLocalConfiguration=false");
        try (JarFile jar = new JarFile(dir.resolve("build/libs/consumer.jar").toFile())) {
            assertNull(jar.getEntry("BOOT-INF/classes/application-local.yml"));
        }
    }
}
