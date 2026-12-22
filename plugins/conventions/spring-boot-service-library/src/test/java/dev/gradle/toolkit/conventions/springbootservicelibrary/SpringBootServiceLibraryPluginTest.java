package dev.gradle.toolkit.conventions.springbootservicelibrary;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.TaskOutcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpringBootServiceLibraryPluginTest {
    private static final String SHOW = """
            group = 'g'
            version = '1'
            dependencies { implementation 'org.yaml:snakeyaml' }
            afterEvaluate {
                println "java=${java.toolchain.languageVersion.get()} heap=${tasks.test.maxHeapSize}"
                println "cache=${tasks.test.systemProperties['spring.test.context.cache.maxSize']}"
                println "checkstyle=${codeQuality.checkstyleVersion.get()} pmd=${codeQuality.pmdVersion.get()}"
                println "spotbugs=${staticAnalysis.spotbugsVersion.get()} level=${staticAnalysis.reportLevel.get()}"
                println "parameters=${tasks.compileJava.options.compilerArgs}"
            }
            def classpath = configurations.runtimeClasspath
            tasks.register('showClasspath') { doLast { println classpath.files*.name } }
            """;

    @TempDir
    Path dir;

    @Test
    void usesPluginDefaultsWithoutRepositoryValues() throws IOException {
        TestBuild build = TestBuild.in(dir).apply("spring-boot-service-library", SHOW).javaSources();
        String configured = build.run("help").getOutput();
        assertTrue(configured.contains("java=21 heap=1g"), configured);
        assertTrue(configured.contains("cache=32"), configured);
        assertTrue(configured.contains("checkstyle=14.5.0 pmd=7.30.0"), configured);
        assertTrue(configured.contains("spotbugs=4.10.5 level=medium"), configured);
        assertTrue(configured.contains("parameters=[-parameters]"), configured);

        BuildResult result = build.runReusingCache("build");
        assertTrue(build.read("build/spring-boot-service/spotbugs-exclude.xml").contains("no config/quality"));
        assertEquals(TaskOutcome.SKIPPED, result.task(":checkstyleTest").getOutcome());
        assertEquals(TaskOutcome.SKIPPED, result.task(":pmdTest").getOutcome());
        assertEquals(TaskOutcome.SKIPPED, result.task(":spotbugsTest").getOutcome());
        try (JarFile jar = new JarFile(dir.resolve("build/libs/consumer-1.jar").toFile())) {
            assertEquals("1", jar.getManifest().getMainAttributes().getValue("Implementation-Version"));
            assertEquals("consumer", jar.getManifest().getMainAttributes().getValue("Implementation-Title"));
        }
    }

    @Test
    void prefersGradlePropertiesOfTheRepository() {
        TestBuild build = TestBuild.in(dir).apply("spring-boot-service-library", SHOW).javaSources();
        build.file("gradle.properties", build.read("gradle.properties") + """
                javaVersion=%d
                testHeap=768m
                testContextCache=8
                checkstyleVersion=14.4.0
                pmdVersion=7.17.0
                spotbugsVersion=4.8.6
                spotbugsReportLevel=low
                forcedVersions=org.yaml:snakeyaml:2.2
                analyzeMainOnly=false
                """.formatted(Runtime.version().feature()));
        String configured = build.run("help").getOutput();
        assertTrue(configured.contains("java=" + Runtime.version().feature() + " heap=768m"), configured);
        assertTrue(configured.contains("cache=8"), configured);
        assertTrue(configured.contains("checkstyle=14.4.0 pmd=7.17.0"), configured);
        assertTrue(configured.contains("spotbugs=4.8.6 level=low"), configured);
        assertTrue(build.run("showClasspath").getOutput().contains("snakeyaml-2.2.jar"));
        assertEquals(TaskOutcome.SUCCESS, build.run("checkstyleTest").task(":checkstyleTest").getOutcome());
    }

    @Test
    void buildScriptOverridesGradleProperties() {
        TestBuild build = TestBuild.in(dir).apply("spring-boot-service-library", SHOW + """
                springBootService { testHeap = '640m' }
                staticAnalysis { spotbugsVersion = '4.9.8' }
                """).javaSources();
        build.file("gradle.properties", build.read("gradle.properties") + "testHeap=768m\nspotbugsVersion=4.8.6\n");
        String configured = build.run("help").getOutput();
        assertTrue(configured.contains("heap=640m"), configured);
        assertTrue(configured.contains("spotbugs=4.9.8"), configured);
    }

    @Test
    void prefersRuleFilesOfTheRepository() {
        TestBuild build = TestBuild.in(dir).apply("spring-boot-service-library", SHOW).javaSources()
                .file("config/quality/spotbugs-exclude.xml", "<FindBugsFilter><!-- own filter --></FindBugsFilter>\n")
                .file("config/quality/checkstyle.xml", """
                        <?xml version="1.0"?>
                        <!DOCTYPE module PUBLIC "-//Checkstyle//DTD Checkstyle Configuration 1.3//EN"
                                "https://checkstyle.org/dtds/configuration_1_3.dtd">
                        <module name="Checker">
                            <module name="RegexpSingleline">
                                <property name="format" value="Demo class"/>
                                <property name="message" value="own checkstyle rule"/>
                            </module>
                        </module>
                        """)
                .file("config/quality/pmd-ruleset.xml", """
                        <?xml version="1.0"?>
                        <ruleset name="own" xmlns="http://pmd.sourceforge.net/ruleset/2.0.0">
                            <description>Own rules</description>
                            <rule ref="category/java/bestpractices.xml/SystemPrintln" message="own pmd rule"/>
                        </ruleset>
                        """);
        assertTrue(build.fail("checkstyleMain").getOutput().contains("own checkstyle rule"));
        assertTrue(build.fail("pmdMain").getOutput().contains("own pmd rule"));
        build.runReusingCache("spotbugsMain");
        assertTrue(build.read("build/spring-boot-service/spotbugs-exclude.xml").contains("own filter"));
    }
}
