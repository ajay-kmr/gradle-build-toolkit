package dev.gradle.toolkit.testsupport;

import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.GradleRunner;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * A temporary consumer build that applies the plugin under test. Configuration cache is always on.
 */
public final class TestBuild {
    private final Path directory;
    private final Map<String, String> environment = new HashMap<>();

    private TestBuild(Path directory) {
        this.directory = directory;
    }

    /**
     * Creates a build with an empty settings file in the directory.
     */
    public static TestBuild in(Path directory) {
        TestBuild build = new TestBuild(directory);
        build.file("settings.gradle", "rootProject.name = 'consumer'\n"
                + "dependencyResolutionManagement { repositories { mavenCentral() } }\n");
        // Run Gradle on the Java of this test, not on whatever JAVA_HOME points to.
        build.file("gradle.properties", "org.gradle.jvmargs=-Xmx768m\norg.gradle.java.home="
                + System.getProperty("java.home").replace("\\", "\\\\") + "\n");
        return build;
    }

    /**
     * Returns the plugin ID of a toolkit module, following the configured toolkit group.
     */
    public static String id(String module) {
        return System.getProperty("toolkit.group", "dev.gradle.toolkit") + "." + module;
    }

    /**
     * Writes the build script: the toolkit plugins to apply, then the rest of the script.
     */
    public TestBuild apply(String modules, String script) {
        StringBuilder text = new StringBuilder("plugins {\n");
        for (String module : modules.split(",")) {
            String name = module.trim();
            text.append("    id '").append(name.startsWith("core:") ? name.substring(5) : id(name)).append("'\n");
        }
        return file("build.gradle", text.append("}\n").append(script).append('\n').toString());
    }

    /**
     * Writes a file relative to the build directory.
     */
    public TestBuild file(String path, String content) {
        try {
            Path target = path(path);
            Files.createDirectories(target.getParent());
            Files.writeString(target, content);
            return this;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Adds a class with one method and a JUnit 5 test for it.
     */
    public TestBuild javaSources() {
        file("src/main/java/demo/Demo.java", """
                package demo;
                
                /** Demo class. */
                public final class Demo {
                    private Demo() {
                    }
                
                    /**
                     * Returns one.
                     *
                     * @return one
                     */
                    public static int one() {
                        return 1;
                    }
                
                    /**
                     * Entry point.
                     *
                     * @param args ignored
                     */
                    public static void main(String[] args) {
                        System.out.println("demo " + one());
                    }
                }
                """);
        return file("src/test/java/demo/DemoTest.java", """
                package demo;
                
                import static org.junit.jupiter.api.Assertions.assertEquals;
                
                import org.junit.jupiter.api.Test;
                
                class DemoTest {
                    @Test
                    void returnsOne() {
                        assertEquals(1, Demo.one());
                    }
                }
                """);
    }

    /**
     * Creates an executable shell script that records its arguments, one per line, in {@code <name>.args}.
     */
    public Path stubExecutable(String name, String body) {
        Path script = path("stubs/" + name);
        file("stubs/" + name, "#!/bin/sh\nfor a in \"$@\"; do printf '%s\\n' \"$a\"; done >> '"
                + path("stubs/" + name + ".args") + "'\n" + body + "\n");
        if (!script.toFile().setExecutable(true)) {
            throw new IllegalStateException("Cannot make executable: " + script);
        }
        return script;
    }

    /**
     * Publishes an empty module to the local Maven repository {@code repo}.
     *
     * @param coordinates  group, name and version, such as {@code g:n:1}
     * @param dependencies coordinates of runtime dependencies
     */
    public TestBuild mavenModule(String coordinates, String... dependencies) {
        String[] id = coordinates.split(":");
        String directoryName = "repo/" + id[0].replace('.', '/') + "/" + id[1] + "/";
        StringBuilder pom = new StringBuilder("<project><modelVersion>4.0.0</modelVersion><groupId>" + id[0]
                + "</groupId><artifactId>" + id[1] + "</artifactId><version>" + id[2] + "</version><dependencies>");
        for (String dependency : dependencies) {
            String[] d = dependency.split(":");
            pom.append("<dependency><groupId>").append(d[0]).append("</groupId><artifactId>").append(d[1])
                    .append("</artifactId><version>").append(d[2]).append("</version></dependency>");
        }
        file(directoryName + id[2] + "/" + id[1] + "-" + id[2] + ".pom", pom + "</dependencies></project>");
        Path jar = path(directoryName + id[2] + "/" + id[1] + "-" + id[2] + ".jar");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(jar))) {
            zip.putNextEntry(new ZipEntry("META-INF/"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        String[] versions = path(directoryName).toFile().list((dir, name) -> !name.endsWith(".xml"));
        Arrays.sort(versions);
        return file(directoryName + "maven-metadata.xml", "<metadata><groupId>" + id[0] + "</groupId><artifactId>" + id[1]
                + "</artifactId><versioning><versions><version>" + String.join("</version><version>", versions)
                + "</version></versions></versioning></metadata>");
    }

    /**
     * Runs Git in the build directory, ignoring the configuration of this machine.
     */
    public TestBuild git(String... arguments) {
        List<String> command = new ArrayList<>(List.of("git", "-c", "user.name=T", "-c", "user.email=t@example.com",
                "-c", "commit.gpgsign=false", "-c", "tag.gpgsign=false"));
        command.addAll(List.of(arguments));
        try {
            ProcessBuilder builder = new ProcessBuilder(command).directory(directory.toFile()).redirectErrorStream(true);
            builder.environment().put("GIT_CONFIG_GLOBAL", "/dev/null");
            builder.environment().put("GIT_CONFIG_SYSTEM", "/dev/null");
            Process process = builder.start();
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (process.waitFor() != 0) {
                throw new IllegalStateException("git " + arguments[0] + " failed: " + output);
            }
            return this;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    /**
     * Makes the build directory a repository on branch {@code main} with everything committed.
     */
    public TestBuild gitRepository(String message) {
        file(".gitignore", ".gradle/\nbuild/\n");
        return git("init", "-q", "-b", "main").git("add", "-A").git("commit", "-q", "-m", message);
    }

    /**
     * Sets an environment variable for the build. Other variables of this machine are not inherited.
     */
    public TestBuild env(String name, String value) {
        environment.put(name, value);
        return this;
    }

    /**
     * Runs the build and expects success.
     */
    public BuildResult run(String... arguments) {
        return runner(arguments).build();
    }

    /**
     * Runs the build and expects failure.
     */
    public BuildResult fail(String... arguments) {
        return runner(arguments).buildAndFail();
    }

    /**
     * Runs the same build until the configuration cache settles, and fails if it is never reused.
     */
    public BuildResult runReusingCache(String... arguments) {
        BuildResult result = null;
        // The first run may create files that were absent while configuring, which costs one more run.
        for (int attempt = 0; attempt < 3; attempt++) {
            result = run(arguments);
            if (attempt > 0 && result.getOutput().contains("Configuration cache entry reused")) {
                return result;
            }
        }
        throw new AssertionError("Configuration cache was not reused:\n" + result.getOutput());
    }

    /**
     * Resolves a path inside the build directory.
     */
    public Path path(String path) {
        return directory.resolve(path);
    }

    /**
     * Reads a file inside the build directory.
     */
    public String read(String path) {
        try {
            return Files.readString(path(path));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private GradleRunner runner(String... arguments) {
        List<String> all = new ArrayList<>(List.of(arguments));
        all.add("--configuration-cache");
        all.add("--stacktrace");
        GradleRunner runner = GradleRunner.create().withProjectDir(directory.toFile()).withArguments(all);
        if (TestBuild.class.getResource("/plugin-under-test-metadata.properties") != null) {
            runner.withPluginClasspath();
        }
        String testKitDirectory = System.getProperty("toolkit.testkit.dir");
        if (testKitDirectory != null) {
            runner.withTestKitDir(new File(testKitDirectory));
        }
        // Never let the CI variables of the machine running these tests leak into the consumer build.
        Map<String, String> effective = new HashMap<>();
        for (String name : List.of("PATH", "HOME", "JAVA_HOME", "TMPDIR", "LANG")) {
            String value = System.getenv(name);
            if (value != null) {
                effective.put(name, value);
            }
        }
        effective.putAll(environment);
        return runner.withEnvironment(effective);
    }
}
