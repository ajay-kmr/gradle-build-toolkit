package dev.gradle.toolkit.conventions.springbootservicelibrary;

import dev.gradle.toolkit.quality.codequality.CodeQualityExtension;
import dev.gradle.toolkit.quality.staticanalysis.StaticAnalysisExtension;
import dev.gradle.toolkit.quality.staticanalysis.StaticAnalysisPlugin;
import org.gradle.api.Project;
import org.gradle.api.Task;
import org.gradle.api.file.Directory;
import org.gradle.api.file.RegularFile;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.provider.Property;
import org.gradle.api.provider.Provider;
import org.gradle.api.provider.ProviderFactory;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.tasks.SourceSetContainer;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.tasks.bundling.Jar;
import org.gradle.api.tasks.compile.JavaCompile;
import org.gradle.api.tasks.testing.Test;
import org.gradle.jvm.toolchain.JavaLanguageVersion;
import org.gradle.language.base.plugins.LifecycleBasePlugin;

import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * The settings that the service conventions share. Every value comes from the repository if it has one, and else from
 * the plugin: Gradle properties for settings, {@code config/quality} for rule files.
 */
public final class ServiceConventions {
    /**
     * Where a repository keeps its own rule files.
     */
    static final String RULES_DIRECTORY = "config/quality";

    private static final List<String> ANALYSIS_TOOLS = List.of("checkstyle", "pmd", "spotbugs");

    /**
     * The JUnit tags of the test classes that are not fast, from the least slow to the slowest. A class without one of
     * them is fast.
     */
    private static final List<String> SPEED_TAGS = List.of("medium", "slow", "very-slow");

    private ServiceConventions() {
    }

    /**
     * Adds {@code static-analysis} and the settings to a project that already has a Java convention.
     *
     * @param project the project of the convention plugin
     */
    public static void apply(Project project) {
        project.getPluginManager().apply(StaticAnalysisPlugin.class);
        SpringBootServiceExtension extension =
                project.getExtensions().create("springBootService", SpringBootServiceExtension.class);
        ProviderFactory providers = project.getProviders();
        extension.getJavaVersion().convention(providers.gradleProperty("javaVersion").map(Integer::valueOf).orElse(21));
        extension.getTestHeap().convention(providers.gradleProperty("testHeap").orElse("1g"));
        extension.getTestContextCache().convention(
                providers.gradleProperty("testContextCache").map(Integer::valueOf).orElse(32));
        extension.getForcedVersions().convention(providers.gradleProperty("forcedVersions")
                .map(ServiceConventions::list).orElse(List.of()));
        // The classes that Maven Surefire runs
        extension.getTestIncludes().convention(
                List.of("**/Test*.class", "**/*Test.class", "**/*Tests.class", "**/*TestCase.class"));
        extension.getAnalyzeMainOnly().convention(
                providers.gradleProperty("analyzeMainOnly").map(Boolean::valueOf).orElse(true));
        compilation(project, extension);
        tests(project, extension);
        analysis(project, extension);
        // Configurations are not lazy, so read the versions once the consumer has set them.
        project.afterEvaluate(evaluated -> {
            Object[] forced = extension.getForcedVersions().get().toArray();
            if (forced.length > 0) {
                project.getConfigurations().matching(configuration -> configuration.getName().endsWith("Classpath"))
                        .configureEach(configuration -> configuration.getResolutionStrategy().force(forced));
            }
        });
    }

    private static void compilation(Project project, SpringBootServiceExtension extension) {
        project.getExtensions().getByType(JavaPluginExtension.class).getToolchain().getLanguageVersion()
                .set(extension.getJavaVersion().map(JavaLanguageVersion::of));
        project.getTasks().withType(JavaCompile.class).configureEach(compile -> {
            compile.getOptions().setEncoding("UTF-8");
            // Spring binds request and query parameters by name
            compile.getOptions().getCompilerArgs().add("-parameters");
        });
        project.getTasks().withType(Jar.class).configureEach(jar -> jar.getManifest().attributes(Map.of(
                "Implementation-Title", project.getName(),
                "Implementation-Version", project.getVersion().toString())));
    }

    private static void tests(Project project, SpringBootServiceExtension extension) {
        project.getTasks().withType(Test.class).configureEach(test -> {
            test.setMaxHeapSize(extension.getTestHeap().get());
            test.jvmArgs("-XX:+HeapDumpOnOutOfMemoryError");
            test.getJvmArgumentProviders().add(
                    new HeapDumpPath(project.getLayout().getBuildDirectory().get().getAsFile().getAbsolutePath()));
            test.systemProperty("spring.test.context.cache.maxSize", extension.getTestContextCache().get());
            test.systemProperty("user.timezone", "UTC");
            test.systemProperty("file.encoding", "UTF-8");
        });
        project.getTasks().named("test", Test.class)
                .configure(test -> test.include(extension.getTestIncludes().get()));

        // The same tests by speed. `test` still runs all of them.
        speedTests(project, extension, "fastTest", null,
                "Runs the fast tests: the classes without the tag medium, slow or very-slow. Run: ./gradlew fastTest");
        speedTests(project, extension, "mediumTest", "medium",
                "Runs the test classes with @Tag(\"medium\"), 1 to 5 seconds each. Run: ./gradlew mediumTest");
        speedTests(project, extension, "slowTest", "slow",
                "Runs the test classes with @Tag(\"slow\"), 5 to 30 seconds each. Run: ./gradlew slowTest");
        speedTests(project, extension, "verySlowTest", "very-slow",
                "Runs the test classes with @Tag(\"very-slow\"), 30 seconds or more each. Run: ./gradlew verySlowTest");
    }

    /**
     * Registers a task for the classes of the {@code test} task that have one speed tag, or none for {@code null}.
     */
    private static void speedTests(Project project, SpringBootServiceExtension extension, String name, String tag,
            String description) {
        // A subclass inherits the tags of its superclass. The slowest one counts, so that a class runs in one task only.
        int firstSlower = tag == null ? 0 : SPEED_TAGS.indexOf(tag) + 1;
        List<String> slower = SPEED_TAGS.subList(firstSlower, SPEED_TAGS.size());
        SourceSet tests = project.getExtensions().getByType(SourceSetContainer.class)
                .getByName(SourceSet.TEST_SOURCE_SET_NAME);
        project.getTasks().register(name, Test.class, test -> {
            test.setGroup(LifecycleBasePlugin.VERIFICATION_GROUP);
            test.setDescription(description);
            test.setTestClassesDirs(tests.getOutput().getClassesDirs());
            test.setClasspath(tests.getRuntimeClasspath());
            test.include(extension.getTestIncludes().get());
            // A repository need not have tests of every speed
            test.getFailOnNoDiscoveredTests().set(false);
            test.useJUnitPlatform(junit -> {
                if (tag != null) {
                    junit.includeTags(tag);
                }
                junit.excludeTags(slower.toArray(String[]::new));
            });
        });
    }

    private static void analysis(Project project, SpringBootServiceExtension extension) {
        Directory rules = project.getLayout().getProjectDirectory().dir(RULES_DIRECTORY);
        CodeQualityExtension quality = project.getExtensions().getByType(CodeQualityExtension.class);
        fromGradleProperty(project, quality.getCheckstyleVersion(), "checkstyleVersion");
        fromGradleProperty(project, quality.getPmdVersion(), "pmdVersion");
        // Without a file of the repository, code-quality uses its bundled rules.
        ifPresent(project, quality.getCheckstyleConfig(), rules.file("checkstyle.xml"));
        ifPresent(project, quality.getPmdRuleSet(), rules.file("pmd-ruleset.xml"));

        StaticAnalysisExtension spotbugs = project.getExtensions().getByType(StaticAnalysisExtension.class);
        fromGradleProperty(project, spotbugs.getSpotbugsVersion(), "spotbugsVersion");
        fromGradleProperty(project, spotbugs.getReportLevel(), "spotbugsReportLevel");
        // SpotBugs needs a file, so a task supplies either the repository's filter or the bundled one.
        TaskProvider<SpotbugsExcludeFilter> filter =
                project.getTasks().register("spotbugsExcludeFilter", SpotbugsExcludeFilter.class, task -> {
                    task.setDescription("Provides the SpotBugs exclude filter of the repository or the bundled one.");
                    task.getRepositoryFilter().from(rules.file("spotbugs-exclude.xml"));
                    task.getFilter().set(project.getLayout().getBuildDirectory()
                            .file("spring-boot-service/spotbugs-exclude.xml"));
                });
        spotbugs.getExcludeFilter().convention(filter.flatMap(SpotbugsExcludeFilter::getFilter));

        SourceSetContainer sourceSets = project.getExtensions().getByType(SourceSetContainer.class);
        project.getTasks().configureEach(task -> {
            if (analyzesOtherThanMain(task, sourceSets) && extension.getAnalyzeMainOnly().get()) {
                task.setEnabled(false);
            }
        });
    }

    /**
     * Makes the Gradle property the default of a setting that already has a default.
     */
    private static void fromGradleProperty(Project project, Property<String> setting, String name) {
        setting.convention(project.getProviders().gradleProperty(name).orElse(setting.get()));
    }

    /**
     * Makes a rule file the default if the repository has it. The file is looked for when the value is read.
     */
    private static void ifPresent(Project project, RegularFileProperty setting, RegularFile file) {
        Provider<File> existing = project.getProviders().provider(() -> file.getAsFile().isFile() ? file.getAsFile() : null);
        setting.convention(project.getLayout().file(existing));
    }

    private static boolean analyzesOtherThanMain(Task task, SourceSetContainer sourceSets) {
        String name = task.getName();
        for (String tool : ANALYSIS_TOOLS) {
            if (name.startsWith(tool)) {
                return sourceSets.stream().anyMatch(sourceSet -> !SourceSet.MAIN_SOURCE_SET_NAME.equals(sourceSet.getName())
                        && name.equals(sourceSet.getTaskName(tool, null)));
            }
        }
        return false;
    }

    private static List<String> list(String commaSeparated) {
        return Arrays.stream(commaSeparated.split(",")).map(String::trim).filter(item -> !item.isEmpty()).toList();
    }
}
