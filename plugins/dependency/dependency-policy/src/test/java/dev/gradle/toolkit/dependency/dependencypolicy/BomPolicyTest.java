package dev.gradle.toolkit.dependency.dependencypolicy;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BomPolicyTest {
    @TempDir
    Path dir;

    /**
     * The BOM c:bom:1 sets g:a to 1 and imports c:other:1, which sets g:b to 1.
     */
    private TestBuild build(String dependencies, String policy) {
        TestBuild build = TestBuild.in(dir).apply("core:java-library,core:maven-publish,dependency-policy", """
                group = 'g'
                version = '1'
                repositories { maven { url = 'repo' } }
                dependencies { %s }
                dependencyPolicy { bom = 'c:bom:1'; %s }
                publishing {
                    publications { lib(MavenPublication) { from components.java } }
                    repositories { maven { url = 'repo' } }
                }
                tasks.register('versions') {
                    def files = configurations.testRuntimeClasspath.incoming.files
                    inputs.files(files)
                    doLast { println 'versions ' + files*.name.sort() }
                }
                """.formatted(dependencies, policy));
        for (String version : new String[]{"1", "2"}) {
            build.mavenModule("g:a:" + version).mavenModule("g:b:" + version).mavenModule("g:free:" + version);
            bom(build, "other", version, managed("g:b:" + version, ""));
            bom(build, "bom", version, managed("g:a:" + version, "")
                    + managed("c:other:" + version, "<type>pom</type><scope>import</scope>"));
        }
        return build.mavenModule("g:needs-b2:1", "g:b:2");
    }

    private static void bom(TestBuild build, String name, String version, String managed) {
        build.file("repo/c/" + name + "/" + version + "/" + name + "-" + version + ".pom",
                "<project><modelVersion>4.0.0</modelVersion><groupId>c</groupId><artifactId>" + name
                        + "</artifactId><version>" + version + "</version><packaging>pom</packaging>"
                        + "<dependencyManagement><dependencies>" + managed
                        + "</dependencies></dependencyManagement></project>");
    }

    private static String managed(String coordinates, String more) {
        String[] id = coordinates.split(":");
        return "<dependency><groupId>" + id[0] + "</groupId><artifactId>" + id[1] + "</artifactId><version>" + id[2]
                + "</version>" + more + "</dependency>";
    }

    @Test
    void setsVersionsInEverySourceSet() {
        TestBuild build = build("api 'g:a'; testImplementation 'g:b'", "");
        assertFalse(build.runReusingCache("check").getOutput().contains("not in the BOM"));
        assertTrue(build.run("versions").getOutput().contains("versions [a-1.jar, b-1.jar]"));
    }

    @Test
    void rejectsOwnVersionEvenIfItIsTheSame() {
        for (String version : new String[]{"1", "2"}) {
            String output = build("implementation 'g:a:" + version + "'", "").fail("check").getOutput();
            assertTrue(output.contains("compileClasspath: g:a:" + version
                    + " declares its own version, but the BOM sets 1. Remove the version"), output);
        }
    }

    @Test
    void namesTheLibraryThatRaisesAVersionOfAnImportedBom() {
        String output = build("implementation 'g:needs-b2:1'", "").fail("check").getOutput();
        assertTrue(output.contains("runtimeClasspath: g:b resolves to 2 instead of 1 from the BOM (required by g:needs-b2:1)"),
                output);
    }

    @Test
    void seesForcedVersions() {
        String output = build("implementation 'g:a'", "").file("build.gradle", build("implementation 'g:a'", "")
                        .read("build.gradle") + "configurations.configureEach { resolutionStrategy.force 'g:a:2' }\n")
                .fail("check").getOutput();
        assertTrue(output.contains("g:a resolves to 2 instead of 1 from the BOM"), output);
    }

    @Test
    void warnsAboutUnlistedDependenciesOrFails() {
        String output = build("implementation 'g:free:1'", "").run("check").getOutput();
        assertTrue(output.contains("Direct dependencies not in the BOM c:bom:1: g:free"), output);
        output = build("implementation 'g:free:1'", "failOnUnmanaged = true").fail("check").getOutput();
        assertTrue(output.contains("g:free is not in the BOM c:bom:1"), output);
    }

    @Test
    void acceptsExceptionsWithAReason() {
        String dependencies = "implementation 'g:a:2'; implementation 'g:free:1'; implementation 'g:needs-b2:1'";
        build(dependencies, "failOnUnmanaged = true; bomExceptions = ['g:a': 'fix', 'g:free': 'new', 'g:*b*': 'fix']")
                .runReusingCache("check");
        assertTrue(build(dependencies, "bomExceptions = ['g:a': ' ']").fail("check").getOutput()
                .contains("gives no reason for 'g:a'"));
        assertTrue(build(dependencies, "bomExceptions = ['a': 'fix']").fail("check").getOutput()
                .contains("bomExceptions contains 'a'"));
    }

    @Test
    void explainsWrongBomSettings() {
        for (String bom : new String[]{"c:bom", "c:bom:1.+"}) {
            assertTrue(build("", "bom = '" + bom + "'").fail("check").getOutput().contains("The BOM is '" + bom + "'"));
        }
        assertTrue(build("", "bom = null; failOnUnmanaged = true").fail("check").getOutput().contains("need a BOM"));
        assertTrue(build("implementation 'g:a:1'", "").file("build.gradle", build("implementation 'g:a:1'", "")
                        .read("build.gradle") + "configurations.compileClasspath { exclude group: 'c' }\n").fail("check")
                .getOutput().contains("compileClasspath: the BOM c:bom:1 is not applied"));
    }

    @Test
    void publishedLibraryBringsItsBomAlong() {
        build("api 'g:a'", "bom = 'c:bom:2'").run("publish");
        String output = build("implementation 'g:consumer:1'", "").file("settings.gradle", "rootProject.name = 'app'\n")
                .fail("check").getOutput();
        assertTrue(output.contains("the BOM c:bom:1 is replaced by version 2 (required by g:consumer:1)"), output);
        build("implementation 'g:consumer:1'; implementation 'g:a'", "bom = 'c:bom:2'").run("check");
    }
}
