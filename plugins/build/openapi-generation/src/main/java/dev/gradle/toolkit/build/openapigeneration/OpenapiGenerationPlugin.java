package dev.gradle.toolkit.build.openapigeneration;

import dev.gradle.toolkit.pluginsupport.Prerequisites;
import org.gradle.api.GradleException;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.file.Directory;
import org.gradle.api.file.ProjectLayout;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.tasks.SourceSetContainer;
import org.gradle.api.tasks.TaskProvider;
import org.openapitools.generator.gradle.plugin.tasks.GenerateTask;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Generates Spring Boot server interfaces and HTTP clients from OpenAPI documents, and compiles them with the project.
 */
public final class OpenapiGenerationPlugin implements Plugin<Project> {
    static final String OUTPUT_DIRECTORY = "generated/openapi";
    static final List<String> PACKAGES = List.of("api", "model", "config");

    private static final String SOURCE_FOLDER = "src/main/java";
    private static final Pattern JAVA_PACKAGE = Pattern.compile("[a-zA-Z_]\\w*(\\.[a-zA-Z_]\\w*)*");
    /**
     * Options that decide where the code goes. The build relies on them, so consumers cannot replace them.
     */
    private static final List<String> RESERVED = List.of("apiPackage", "modelPackage", "configPackage", "sourceFolder");

    @Override
    public void apply(Project project) {
        Prerequisites.warnWithoutJava(project, "openapi-generation");
        OpenapiGenerationExtension extension =
                project.getExtensions().create("openapiGeneration", OpenapiGenerationExtension.class);
        Prerequisites.warnUnless(project, "openapi-generation", "has no effect",
                "it has no server or client. Configure one in openapiGeneration",
                () -> !extension.getServers().isEmpty() || !extension.getClients().isEmpty());
        ProjectLayout layout = project.getLayout();
        extension.getServers().configureEach(code -> defaults(code, layout));
        extension.getClients().configureEach(code -> defaults(code, layout));
        project.getPluginManager().withPlugin("java", plugin -> {
            extension.getServers().all(code -> generate(project, code, Side.SERVER));
            extension.getClients().all(code -> generate(project, code, Side.CLIENT));
            project.afterEvaluate(evaluated -> GeneratedCodeChecks.leaveOut(project, checkedPackages(extension)));
        });
    }

    private static void defaults(OpenapiCode code, ProjectLayout layout) {
        code.getDocument().convention(
                layout.getProjectDirectory().file("src/main/openapi/" + code.getName() + ".yaml"));
    }

    private static void generate(Project project, OpenapiCode code, Side side) {
        String directory = code.getName() + "-" + side.title().toLowerCase(Locale.ROOT);
        Provider<Directory> output =
                project.getLayout().getBuildDirectory().dir(OUTPUT_DIRECTORY + "/" + directory);
        TaskProvider<GenerateTask> task =
                project.getTasks().register(side.taskName(code.getName()), GenerateTask.class, generate -> {
                    generate.setGroup("build");
                    generate.setDescription("Generates the " + code.getName() + " " + side.name().toLowerCase(
                            Locale.ROOT) + " from its OpenAPI document.");
                    generate.getGeneratorName().set("spring");
                    generate.getLibrary().set(side.library());
                    generate.getInputSpec().set(code.getDocument());
                    trackReferencedFiles(project, code, generate);
                    generate.getOutputDir().set(output);
                    // Otherwise classes of removed operations and models would stay.
                    generate.getCleanupOutput().set(true);
                    generate.getApiPackage().set(code.getBasePackage().map(base -> base + ".api"));
                    generate.getModelPackage().set(code.getBasePackage().map(base -> base + ".model"));
                    generate.getConfigOptions().putAll(side.options());
                    generate.getConfigOptions().putAll(code.getOptions());
                    generate.getConfigOptions().put("configPackage", code.getBasePackage().map(base -> base + ".config"));
                    generate.getConfigOptions().put("sourceFolder", SOURCE_FOLDER);
                    generate.getGenerateApiTests().set(false);
                    generate.getGenerateModelTests().set(false);
                    generate.getGenerateApiDocumentation().set(false);
                    generate.getGenerateModelDocumentation().set(false);
                });
        project.getExtensions().getByType(SourceSetContainer.class).getByName(SourceSet.MAIN_SOURCE_SET_NAME)
                .getJava().srcDir(project.files(output.map(root -> root.dir(SOURCE_FOLDER))).builtBy(task));
    }

    /**
     * The generator only tracks the document itself, but the document can refer to files next to it.
     */
    private static void trackReferencedFiles(Project project, OpenapiCode code, GenerateTask task) {
        task.getInputs().files(project.fileTree(code.getDocument().map(file -> file.getAsFile().getParentFile()),
                        tree -> tree.include("**/*.yaml", "**/*.yml", "**/*.json")
                                .exclude("**/build/**", "**/.*/**", "**/node_modules/**")))
                .withPropertyName("referencedFiles").withPathSensitivity(PathSensitivity.RELATIVE);
    }

    /**
     * Returns the base packages, or fails if one is missing, wrong or used twice.
     */
    private static List<String> checkedPackages(OpenapiGenerationExtension extension) {
        Map<String, String> owners = new HashMap<>();
        extension.getServers().forEach(code -> check(code, "openapiGeneration.servers." + code.getName(), owners));
        extension.getClients().forEach(code -> check(code, "openapiGeneration.clients." + code.getName(), owners));
        return owners.keySet().stream().sorted().toList();
    }

    private static void check(OpenapiCode code, String path, Map<String, String> owners) {
        String base = code.getBasePackage().getOrNull();
        if (base == null) {
            throw new GradleException(path + ".basePackage is not set. Set the Java package for the generated code, "
                    + "for example 'com.example." + code.getName() + "'.");
        }
        if (!JAVA_PACKAGE.matcher(base).matches()) {
            throw new GradleException(path + ".basePackage is '" + base + "', which is not a Java package. "
                    + "Use a name such as 'com.example.orders'.");
        }
        String other = owners.putIfAbsent(base, path);
        if (other != null) {
            throw new GradleException(other + " and " + path + " have the same basePackage '" + base
                    + "'. Give each its own package.");
        }
        for (String option : RESERVED) {
            if (code.getOptions().get().containsKey(option)) {
                throw new GradleException(path + ".options must not contain '" + option
                        + "'. Use basePackage to choose the packages.");
            }
        }
    }
}
