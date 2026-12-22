package dev.gradle.toolkit.dependency.dependencypolicy;

import dev.gradle.toolkit.dependency.dependencyreport.ResolvedGraph;
import dev.gradle.toolkit.fileutils.TextFiles;
import dev.gradle.toolkit.validationutils.ValidationResult;
import dev.gradle.toolkit.validationutils.Violation;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.artifacts.component.ModuleComponentIdentifier;
import org.gradle.api.artifacts.component.ModuleComponentSelector;
import org.gradle.api.artifacts.result.DependencyResult;
import org.gradle.api.artifacts.result.ResolvedComponentResult;
import org.gradle.api.artifacts.result.ResolvedDependencyResult;
import org.gradle.api.artifacts.result.UnresolvedDependencyResult;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Checks resolved graphs and reports every violation.
 */
@DisableCachingByDefault(because = "The check is faster than loading from the cache")
public abstract class CheckDependencyPolicy extends DefaultTask {
    private static final Pattern DYNAMIC = Pattern.compile(".*\\+|latest\\..*|[\\[(\\]].*");

    private static final Pattern MODULE = Pattern.compile("[^:\\s]+:[^:\\s]+(:[^:\\s]+)?");

    /**
     * The resolved graphs by configuration name.
     */
    @Input
    public abstract MapProperty<String, ResolvedComponentResult> getRoots();

    /**
     * Banned module patterns.
     */
    @Input
    public abstract ListProperty<String> getBannedModules();

    /**
     * Whether dynamic versions may be requested.
     */
    @Input
    public abstract Property<Boolean> getAllowDynamicVersions();

    /**
     * Whether snapshots may be used.
     */
    @Input
    public abstract Property<Boolean> getAllowSnapshots();

    /**
     * The BOM as group:name:version.
     */
    @Input
    @Optional
    public abstract Property<String> getBom();

    /**
     * The reasons why modules may differ from the BOM, by module pattern.
     */
    @Input
    public abstract MapProperty<String, String> getBomExceptions();

    /**
     * Whether a direct dependency that the BOM does not list is a violation.
     */
    @Input
    public abstract Property<Boolean> getFailOnUnmanaged();

    /**
     * The report to write.
     */
    @OutputFile
    public abstract RegularFileProperty getReportFile();

    /**
     * Checks the graphs.
     */
    @TaskAction
    public void check() throws IOException {
        for (String banned : getBannedModules().get()) {
            if (!MODULE.matcher(banned).matches()) {
                throw new GradleException("dependencyPolicy.bannedModules contains '" + banned + "', which matches no "
                        + "module. Write it as group:name or group:name:version, for example '*:" + example(banned) + "'.");
            }
        }
        requireValidBomSettings();
        Set<Violation> violations = new LinkedHashSet<>();
        Set<String> unmanaged = new TreeSet<>();
        for (Map.Entry<String, ResolvedComponentResult> entry : new TreeMap<>(getRoots().get()).entrySet()) {
            ResolvedGraph.visit(entry.getValue(), edge -> check(entry.getKey(), edge, violations));
            if (getBom().isPresent()) {
                BomCheck bom = new BomCheck(entry.getKey(), entry.getValue(), getBom().get(), this::isExempt);
                violations.addAll(bom.violations());
                unmanaged.addAll(bom.unmanaged());
            }
        }
        String notListed = "not in the BOM " + getBom().getOrNull() + ": ";
        if (getFailOnUnmanaged().get()) {
            unmanaged.forEach(module -> violations.add(new Violation("dependencies", module + " is " + notListed
                    + "nobody has approved a version.",
                    "Add it to the BOM, or add a reason to dependencyPolicy.bomExceptions.")));
        } else if (!unmanaged.isEmpty()) {
            getLogger().warn("Direct dependencies {}{}", notListed, String.join(", ", unmanaged));
        }
        ValidationResult result = new ValidationResult(new ArrayList<>(violations));
        String report = result.isValid() ? "No violations\n"
                + (unmanaged.isEmpty() ? "" : "Direct dependencies " + notListed + String.join(", ", unmanaged) + "\n") : result.describe("Dependency policy violated:") + "\n";
        TextFiles.write(getReportFile().get().getAsFile().toPath(), report);
        if (!result.isValid()) {
            throw new GradleException(report.strip());
        }
    }

    private void check(String configuration, DependencyResult edge, Set<Violation> violations) {
        if (!getAllowDynamicVersions().get() && edge.getRequested() instanceof ModuleComponentSelector selector
                && DYNAMIC.matcher(selector.getVersion()).matches()) {
            violations.add(new Violation(configuration, selector.getDisplayName() + " requests a dynamic version.",
                    "Use a fixed version or set dependencyPolicy.allowDynamicVersions."));
        }
        if (edge instanceof UnresolvedDependencyResult missing) {
            violations.add(new Violation(configuration, missing.getAttempted().getDisplayName() + " cannot be resolved.",
                    "Correct the coordinates or repositories."));
        }
        if (edge instanceof ResolvedDependencyResult resolved
                && resolved.getSelected().getId() instanceof ModuleComponentIdentifier module) {
            String via = " (required by " + edge.getFrom().getId().getDisplayName() + ")";
            for (String banned : getBannedModules().get()) {
                if (matches(banned, module)) {
                    violations.add(new Violation(configuration, module.getDisplayName() + " is banned by '" + banned
                            + "'" + via + ".", "Exclude or replace it."));
                }
            }
            if (!getAllowSnapshots().get() && module.getVersion().endsWith("-SNAPSHOT")) {
                violations.add(new Violation(configuration, module.getDisplayName() + " is a snapshot" + via + ".",
                        "Use a release or set dependencyPolicy.allowSnapshots."));
            }
        }
    }

    private void requireValidBomSettings() {
        if (!getBom().isPresent() && (getFailOnUnmanaged().get() || !getBomExceptions().get().isEmpty())) {
            throw new GradleException("dependencyPolicy.failOnUnmanaged and bomExceptions need a BOM. "
                    + "Set dependencyPolicy.bom or toolkitSettings.bom.");
        }
        getBomExceptions().get().forEach((module, reason) -> {
            if (!module.matches("[^:\\s]+:[^:\\s]+")) {
                throw new GradleException("dependencyPolicy.bomExceptions contains '" + module
                        + "', which matches no module. Write it as group:name.");
            }
            if (reason.isBlank()) {
                throw new GradleException("dependencyPolicy.bomExceptions gives no reason for '" + module + "'.");
            }
        });
    }

    private boolean isExempt(String module) {
        return getBomExceptions().get().keySet().stream().anyMatch(pattern -> matches(pattern, module));
    }

    private static String example(String banned) {
        return banned.matches("[^:\\s]+") ? banned : "commons-logging";
    }

    private static boolean matches(String banned, ModuleComponentIdentifier module) {
        String text = module.getGroup() + ":" + module.getModule();
        if (List.of(banned.split(":")).size() > 2) {
            text += ":" + module.getVersion();
        }
        return matches(banned, text);
    }

    private static boolean matches(String pattern, String text) {
        return Pattern.matches(Pattern.quote(pattern).replace("*", "\\E.*\\Q"), text);
    }
}
