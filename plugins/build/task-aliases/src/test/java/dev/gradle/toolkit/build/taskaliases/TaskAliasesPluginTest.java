package dev.gradle.toolkit.build.taskaliases;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.TaskOutcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskAliasesPluginTest {
    private static final String JUNIT = "testing { suites { test { useJUnitJupiter('5.11.4') } } }\n";
    private static final String DEPLOY = "taskAliases { alias 'deploy', 'build', 'publish' }\n";

    @TempDir
    Path dir;

    @Test
    void addsNothingByItself() {
        TestBuild build = TestBuild.in(dir).apply("core:java,task-aliases", "");
        assertFalse(build.run("tasks", "--all").getOutput().contains("Alias for"));
    }

    @Test
    void runsConfiguredAliases() {
        TestBuild build = TestBuild.in(dir).file("settings.gradle", "include 'sub'\n").apply("core:base,task-aliases", """
                tasks.register('hello') { doLast { println 'hello' } }
                taskAliases {
                    alias 'hi', 'hello', ':sub:bye'
                    alias 'greet', 'hi'
                    aliases.put('install', ['build'])
                }
                """).file("sub/build.gradle", "tasks.register('bye') { doLast { println 'bye' } }\n");
        BuildResult result = build.runReusingCache("greet");
        assertTrue(result.getOutput().contains("hello") && result.getOutput().contains("bye"));
        assertNotNull(build.run("install").task(":build"));
        assertTrue(build.run("tasks").getOutput().contains("install - Alias for build."));
    }

    @Test
    void publishesOnlyAfterTestsPass() {
        TestBuild build = TestBuild.in(dir).apply("core:java,core:maven-publish,task-aliases", JUNIT + DEPLOY + """
                group = 'g'
                version = '1'
                publishing {
                    publications { lib(MavenPublication) { from components.java } }
                    repositories { maven { url = 'repo' } }
                }
                """).javaSources();
        String test = build.read("src/test/java/demo/DemoTest.java");
        build.file("src/test/java/demo/DemoTest.java", test.replace("assertEquals(1,", "assertEquals(2,"));
        assertEquals(TaskOutcome.FAILED, build.fail("deploy").task(":test").getOutcome());
        assertFalse(Files.exists(dir.resolve("repo")));
        build.file("src/test/java/demo/DemoTest.java", test).run("deploy");
        assertTrue(Files.exists(dir.resolve("repo/g/consumer/1/consumer-1.jar")));
    }

    @Test
    void refusesToPublishNothing() {
        TestBuild build = TestBuild.in(dir).apply("core:java,core:maven-publish,task-aliases", DEPLOY);
        BuildResult result = build.fail("deploy");
        assertTrue(result.getOutput().contains("The alias 'deploy' would publish nothing, because root project 'consumer'"));
        assertNull(result.task(":compileJava"));
        build.run("tasks", "--all");
        build.run("build", "publish");
        // Other plugins attach their own uploads to "publish".
        build.apply("core:java,core:maven-publish,task-aliases",
                DEPLOY + "def upload = tasks.register('upload') { }\ntasks.named('publish') { dependsOn upload }");
        assertNotNull(build.runReusingCache("deploy").task(":upload"));
    }

    @Test
    void explainsWrongAliases() {
        assertProblem("'a:b', 'build'", "is not a valid task name");
        assertProblem("'build', 'check'", "'build' is already a task of root project 'consumer'");
        assertProblem("'none'", "names no task to run");
        assertProblem("'fresh', 'clean', 'build'", "run './gradlew clean fresh'");
        TestBuild.in(dir).apply("core:base,task-aliases", "taskAliases { alias 'wipe', 'clean' }").run("wipe");
        assertTrue(TestBuild.in(dir).apply("core:base,task-aliases", "taskAliases { alias 'x', 'missing' }")
                .fail("x").getOutput().contains("Task with name 'missing' not found"));
    }

    private void assertProblem(String alias, String problem) {
        String output = TestBuild.in(dir).apply("core:base,task-aliases", "taskAliases { alias " + alias + " }")
                .fail("help").getOutput();
        assertTrue(output.contains(problem), output);
    }
}
