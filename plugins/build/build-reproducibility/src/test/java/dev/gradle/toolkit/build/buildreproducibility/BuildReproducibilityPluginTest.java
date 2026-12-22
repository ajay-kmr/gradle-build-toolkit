package dev.gradle.toolkit.build.buildreproducibility;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.nio.file.attribute.PosixFilePermissions;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuildReproducibilityPluginTest {
    @TempDir
    Path one;
    @TempDir
    Path two;

    private static TestBuild build(Path dir) {
        TestBuild build = TestBuild.in(dir).apply("core:application,build-reproducibility",
                        "version = '1'\napplication { mainClass = 'demo.Demo' }").javaSources()
                .file("src/main/resources/a.txt", "a").file("src/dist/tool.sh", "x");
        assertTrue(dir.resolve("src/dist/tool.sh").toFile().setExecutable(true));
        return build;
    }

    @Test
    void archivesAreIdenticalAcrossDirectories() throws IOException {
        build(one).runReusingCache("jar", "distZip", "distTar");
        TestBuild other = build(two);
        Path resource = two.resolve("src/main/resources/a.txt");
        Files.setPosixFilePermissions(resource, PosixFilePermissions.fromString("rw-rw-rw-"));
        Files.setLastModifiedTime(resource, FileTime.fromMillis(0));
        other.run("jar", "distZip", "distTar");
        for (String name : new String[]{"libs/consumer-1.jar", "distributions/consumer-1.zip", "distributions/consumer-1.tar"}) {
            assertArrayEquals(Files.readAllBytes(one.resolve("build/" + name)), Files.readAllBytes(two.resolve("build/" + name)), name);
        }
        other.file("build.gradle", other.read("build.gradle")
                + "tasks.register('unzip', Copy) { from zipTree('build/distributions/consumer-1.zip'); into 'out' }");
        other.run("unzip");
        assertTrue(Files.isExecutable(two.resolve("out/consumer-1/tool.sh")));
        assertTrue(Files.isExecutable(two.resolve("out/consumer-1/bin/consumer")));
    }
}
