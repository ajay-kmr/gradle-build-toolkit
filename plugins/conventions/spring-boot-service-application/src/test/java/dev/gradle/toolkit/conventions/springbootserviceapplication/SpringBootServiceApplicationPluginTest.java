package dev.gradle.toolkit.conventions.springbootserviceapplication;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.TaskOutcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpringBootServiceApplicationPluginTest {
    @TempDir
    Path dir;

    private TestBuild application() {
        return TestBuild.in(dir).apply("spring-boot-service-application", """
                version = '1'
                dependencies {
                    implementation 'org.springframework.boot:spring-boot-starter'
                    testImplementation 'org.springframework.boot:spring-boot-starter-test'
                }
                afterEvaluate {
                    println "heap=${tasks.test.maxHeapSize} spotbugs=${staticAnalysis.spotbugsVersion.get()}"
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
    }

    @Test
    void buildsExecutableJarWithPluginDefaults() throws IOException {
        TestBuild build = application();
        String configured = build.run("help").getOutput();
        assertTrue(configured.contains("heap=1g spotbugs=4.10.5"), configured);
        BuildResult result = build.runReusingCache("build");
        assertNotNull(result.task(":bootJar"));
        assertNotNull(result.task(":spotbugsMain"));
        assertEquals(TaskOutcome.SKIPPED, result.task(":checkstyleTest").getOutcome());
        assertTrue(build.read("build/spring-boot-service/spotbugs-exclude.xml").contains("no config/quality"));
        try (JarFile jar = new JarFile(dir.resolve("build/libs/consumer-1.jar").toFile())) {
            assertEquals("1", jar.getManifest().getMainAttributes().getValue("Implementation-Version"));
            assertNotNull(jar.getManifest().getMainAttributes().getValue("Start-Class"));
        }
    }

    @Test
    void prefersValuesOfTheRepository() {
        TestBuild build = application()
                .file("config/quality/spotbugs-exclude.xml", "<FindBugsFilter><!-- own filter --></FindBugsFilter>\n");
        build.file("gradle.properties", build.read("gradle.properties") + "testHeap=768m\nspotbugsVersion=4.8.6\n");
        BuildResult result = build.run("spotbugsMain");
        assertTrue(result.getOutput().contains("heap=768m spotbugs=4.8.6"), result.getOutput());
        assertTrue(build.read("build/spring-boot-service/spotbugs-exclude.xml").contains("own filter"));
    }
}
