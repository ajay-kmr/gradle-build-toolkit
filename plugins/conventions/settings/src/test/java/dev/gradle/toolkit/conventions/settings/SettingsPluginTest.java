package dev.gradle.toolkit.conventions.settings;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.gradle.testkit.runner.BuildResult;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsPluginTest {
    private static final String REPOSITORIES = """
            gradle.settingsEvaluated {
                println "repositories=" + it.dependencyResolutionManagement.repositories.collect { r -> r.name + '@' + r.url }
            }
            """;

    @TempDir
    static Path published;

    @TempDir
    Path dir;

    /**
     * Publishes two stand-ins for toolkit plugins. The first brings the second along, as a convention does.
     */
    @BeforeAll
    static void publishPlugins() throws IOException {
        Properties toolkit = new Properties();
        try (InputStream input = SettingsPlugin.class.getResourceAsStream("toolkit.properties")) {
            toolkit.load(input);
        }
        TestBuild build = TestBuild.in(published)
                .file("settings.gradle", "rootProject.name = 'plugins'\ninclude 'outer', 'inner'\n");
        for (String name : new String[]{"outer", "inner"}) {
            build.file(name + "/build.gradle", """
                    plugins { id 'groovy-gradle-plugin'; id 'maven-publish' }
                    group = '%s'
                    version = '%s'
                    publishing { repositories { maven { url = rootProject.file('repo') } } }
                    """.formatted(toolkit.getProperty("group"), toolkit.getProperty("version"))
                    + (name.equals("outer") ? "dependencies { implementation project(':inner') }\n" : ""));
            build.file(name + "/src/main/groovy/" + TestBuild.id(name) + ".gradle",
                    "println \"applied " + name + " to ${project.path}\"\n");
        }
        build.run("publish");
    }

    private TestBuild consumer(String settings) {
        return TestBuild.in(dir).file("settings.gradle", """
                pluginManagement { repositories { maven { url = '%s' } } }
                plugins { id '%s' }
                %s
                """.formatted(published.resolve("repo").toUri(), TestBuild.id("settings"), settings));
    }

    @Test
    void givesToolkitPluginsTheirVersion() {
        TestBuild build = consumer("").apply("outer", "");
        assertTrue(build.run("help").getOutput().contains("applied outer to :"));
        build.runReusingCache("help");
    }

    @Test
    void worksWhenAParentProjectAlreadyLoadedThePlugin() {
        TestBuild build = consumer("include 'a', 'b'").apply("outer", "")
                .file("a/build.gradle", "plugins { id '" + TestBuild.id("outer") + "' }\n")
                .file("b/build.gradle", "plugins { id '" + TestBuild.id("inner") + "' }\n");
        String output = build.run("help").getOutput();
        assertTrue(output.contains("applied outer to :a"), output);
        assertTrue(output.contains("applied inner to :b"), output);
    }

    @Test
    void keepsExplicitVersionsAndOtherPlugins() {
        TestBuild build = consumer("")
                .file("build.gradle", "plugins { id '" + TestBuild.id("outer") + "' version '0.0.1' }\n");
        assertTrue(build.fail("help").getOutput().contains("version: '0.0.1'"));
        build.file("build.gradle", "plugins { id 'com.example.other' }\n");
        assertFalse(build.fail("help").getOutput().contains("'com.example.other', version"));
    }

    @Test
    void addsRepositories() {
        TestBuild build = consumer(REPOSITORIES).file("build.gradle", "");
        String output = build.run("help").getOutput();
        assertTrue(output.contains("repositories=[MavenRepo@"), output);
        output = build.run("help", "-PtoolkitRepositoryUrl=https://repo.invalid/m2").getOutput();
        assertTrue(output.contains("repositories=[internal@https://repo.invalid/m2, MavenRepo@"), output);
        build = consumer("toolkitSettings { repositoryUrl = 'https://other.invalid/'; useMavenCentral = false }\n"
                + REPOSITORIES);
        output = build.run("help").getOutput();
        assertTrue(output.contains("repositories=[internal@https://other.invalid/]"), output);
    }

    @Test
    void resolvesDependenciesWithCredentialsOnlyWhenGiven() {
        TestBuild build = consumer("toolkitSettings { repositoryUrl = uri('repo').toString(); useMavenCentral = false }")
                .mavenModule("g:n:1").apply("core:java", """
                        dependencies { implementation 'g:n:1' }
                        tasks.register('files', Copy) { from configurations.runtimeClasspath; into 'out' }
                        """);
        build.run("files");
        assertTrue(dir.resolve("out/n-1.jar").toFile().isFile());
        build = consumer("toolkitSettings { repositoryUrl = 'https://repo.invalid/' }\ngradle.settingsEvaluated {"
                + " println 'user=' + it.dependencyResolutionManagement.repositories.internal.credentials.username }")
                .file("build.gradle", "");
        String output = build.run("help", "-PinternalUsername=u", "-PinternalPassword=s3cret").getOutput();
        assertTrue(output.contains("user=u"), output);
        assertFalse(output.contains("s3cret"), output);
    }

    @Test
    void enforcesTheBomInEveryJavaProject() {
        TestBuild build = consumer("include 'a', 'b', 'docs'\n"
                + "toolkitSettings { repositoryUrl = uri('repo').toString(); useMavenCentral = false; bom = 'c:bom:1' }")
                .mavenModule("g:n:1").mavenModule("g:n:2").file("build.gradle", "")
                .file("repo/c/bom/1/bom-1.pom", "<project><modelVersion>4.0.0</modelVersion><groupId>c</groupId>"
                        + "<artifactId>bom</artifactId><version>1</version><packaging>pom</packaging><dependencyManagement>"
                        + "<dependencies><dependency><groupId>g</groupId><artifactId>n</artifactId><version>1</version>"
                        + "</dependency></dependencies></dependencyManagement></project>")
                .file("a/build.gradle", "plugins { id 'java' }\ndependencies { implementation 'g:n' }\n")
                .file("b/build.gradle", "plugins { id 'java'; id '" + TestBuild.id("dependency-policy") + "' }\n"
                        + "dependencies { implementation 'g:n' }\n")
                .file("docs/build.gradle", "plugins { id 'base' }\n");
        build.runReusingCache("check");
        build.file("a/build.gradle", "plugins { id 'java' }\ndependencies { implementation 'g:n:2' }\n");
        String output = build.fail("check").getOutput();
        assertTrue(output.contains("g:n:2 declares its own version, but the BOM sets 1"), output);
    }

    private TestBuild aliases(String aliases) {
        return consumer("include 'lib', 'app', 'docs'\ntoolkitSettings { " + aliases + " }").file("build.gradle", "")
                .file("lib/build.gradle", "plugins { id 'java'; id 'maven-publish' }\ngroup = 'g'\nversion = '1'\n"
                        + "publishing { publications { lib(MavenPublication) { from components.java } }\n"
                        + "repositories { maven { url = rootProject.file('out') } } }\n")
                .file("app/build.gradle", "plugins { id 'java'; id '" + TestBuild.id("task-aliases") + "' }\n"
                        + "afterEvaluate { tasks.register('late') { } }\n")
                .file("docs/build.gradle", "");
    }

    @Test
    void sharesAliasesWithEveryProject() {
        TestBuild build = aliases("alias 'all', 'deploy'; alias 'deploy', 'build', 'publish'; alias 'go', ':app:jar'\n"
                + "alias 'end', 'late'");
        BuildResult result = build.runReusingCache("all");
        assertNotNull(result.task(":lib:publish"));
        assertNotNull(result.task(":app:build"));
        assertNull(result.task(":docs:all"));
        assertNull(result.task(":all"));
        assertNotNull(build.run("go").task(":app:jar"));
        assertNotNull(build.run("end").task(":app:late"));
        assertNotNull(build.run("--configure-on-demand", ":app:deploy").task(":app:build"));
    }

    @Test
    void letsAProjectReplaceASharedAlias() {
        TestBuild build = aliases("alias 'install', 'build'");
        build.file("app/build.gradle", "plugins { id 'java'; id '" + TestBuild.id("task-aliases") + "' }\n"
                + "taskAliases { alias 'install', 'classes' }\n");
        BuildResult result = build.run("install");
        assertNotNull(result.task(":lib:build"));
        assertNotNull(result.task(":app:classes"));
        assertNull(result.task(":app:build"));
    }

    @Test
    void explainsWrongSharedAliases() {
        assertFailure("alias 'ci', 'check', 'asemble'", "ci", "runs 'asemble', but no project has that task.");
        assertFailure("alias 'ci', 'asemble'", "ci", "Task 'ci' not found");
        assertFailure("alias 'start', 'app:jar'", "help", "Start the path with a colon");
        assertFailure("alias 'jar', 'build'", "help", "is already a task of project ':");
        assertFailure("alias 'fresh', 'clean', 'build'", "help", "run './gradlew clean fresh'");
        TestBuild build = aliases("alias 'deploy', 'publish'");
        build.file("lib/build.gradle", "plugins { id 'java'; id 'maven-publish' }\n");
        String output = build.fail("deploy").getOutput();
        assertTrue(output.contains("would publish nothing, because project ':lib'"), output);
    }

    private void assertFailure(String aliases, String task, String problem) {
        String output = aliases(aliases).fail(task).getOutput();
        assertTrue(output.contains(problem), output);
    }

    @Test
    void addsNoPolicyWithoutABom() {
        TestBuild build = consumer("").apply("core:java", "");
        assertFalse(build.run("tasks", "--all").getOutput().contains("checkDependencyPolicy"));
    }
}
