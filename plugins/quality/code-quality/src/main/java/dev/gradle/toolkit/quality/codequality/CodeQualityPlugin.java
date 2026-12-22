package dev.gradle.toolkit.quality.codequality;

import dev.gradle.toolkit.pluginsupport.Prerequisites;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.plugins.quality.CheckstyleExtension;
import org.gradle.api.plugins.quality.CheckstylePlugin;
import org.gradle.api.plugins.quality.PmdExtension;
import org.gradle.api.plugins.quality.PmdPlugin;
import org.gradle.api.resources.TextResource;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Runs Checkstyle and PMD with bundled rules that consumers can replace.
 */
public final class CodeQualityPlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        Prerequisites.warnWithoutJava(project, "code-quality");
        CodeQualityExtension extension =
                project.getExtensions().create("codeQuality", CodeQualityExtension.class);
        extension.getCheckstyleVersion().convention("14.5.0");
        extension.getPmdVersion().convention("7.30.0");
        extension.getFailOnViolation().convention(true);
        project.getPluginManager().withPlugin("java", plugin -> {
            project.getPluginManager().apply(CheckstylePlugin.class);
            project.getPluginManager().apply(PmdPlugin.class);
            // The upstream extensions are not lazy, so read ours once the consumer has set it.
            project.afterEvaluate(evaluated -> {
                CheckstyleExtension checkstyle = project.getExtensions().getByType(CheckstyleExtension.class);
                checkstyle.setToolVersion(extension.getCheckstyleVersion().get());
                checkstyle.setConfig(rules(project, extension.getCheckstyleConfig(), "checkstyle.xml"));
                checkstyle.setIgnoreFailures(!extension.getFailOnViolation().get());
                checkstyle.setMaxWarnings(0);
                PmdExtension pmd = project.getExtensions().getByType(PmdExtension.class);
                pmd.setToolVersion(extension.getPmdVersion().get());
                pmd.setRuleSets(List.of());
                pmd.setRuleSetConfig(rules(project, extension.getPmdRuleSet(), "pmd.xml"));
                pmd.setIgnoreFailures(!extension.getFailOnViolation().get());
                pmd.setConsoleOutput(true);
            });
        });
    }

    private static TextResource rules(Project project, RegularFileProperty custom, String bundled) {
        if (custom.isPresent()) {
            return project.getResources().getText().fromFile(custom.get().getAsFile());
        }
        try (InputStream in = CodeQualityPlugin.class.getResourceAsStream(bundled)) {
            return project.getResources().getText().fromString(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
