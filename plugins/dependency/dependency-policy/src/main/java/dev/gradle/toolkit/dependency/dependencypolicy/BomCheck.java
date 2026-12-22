package dev.gradle.toolkit.dependency.dependencypolicy;

import dev.gradle.toolkit.dependency.dependencyreport.ResolvedGraph;
import dev.gradle.toolkit.validationutils.Violation;
import org.gradle.api.artifacts.ModuleVersionIdentifier;
import org.gradle.api.artifacts.VersionConstraint;
import org.gradle.api.artifacts.component.ModuleComponentIdentifier;
import org.gradle.api.artifacts.component.ModuleComponentSelector;
import org.gradle.api.artifacts.result.DependencyResult;
import org.gradle.api.artifacts.result.ResolvedComponentResult;
import org.gradle.api.artifacts.result.ResolvedDependencyResult;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * Compares one resolved graph with the BOM that it contains.
 */
final class BomCheck {
    private static final Pattern RANGE = Pattern.compile(".*\\+|latest\\..*|[\\[(\\]].*");
    private static final String REMEDY = "Use the version of the BOM, update the BOM, or add a reason to "
            + "dependencyPolicy.bomExceptions.";

    private final String configuration;
    private final String bom;
    private final Predicate<String> exempt;
    /**
     * The versions from the BOM and those it imports, by group:name. Only modules in the graph are known.
     */
    private final Map<String, Set<String>> managed = new TreeMap<>();
    /**
     * The edges that lead to each component.
     */
    private final Map<ResolvedComponentResult, Set<ResolvedDependencyResult>> incoming = new LinkedHashMap<>();
    private final Set<Violation> violations = new LinkedHashSet<>();
    private final Set<String> unmanaged = new TreeSet<>();

    /**
     * Checks the graph.
     *
     * @param bom    the coordinates of the BOM as group:name:version
     * @param exempt whether a module, as group:name, may differ from the BOM
     */
    BomCheck(String configuration, ResolvedComponentResult root, String bom, Predicate<String> exempt) {
        this.configuration = configuration;
        this.bom = bom;
        this.exempt = exempt;
        ResolvedGraph.visit(root, edge -> {
            if (edge instanceof ResolvedDependencyResult resolved) {
                incoming.computeIfAbsent(resolved.getSelected(), component -> new LinkedHashSet<>()).add(resolved);
            }
        });
        ResolvedComponentResult applied = incoming.keySet().stream().filter(this::isBom).findFirst().orElse(null);
        if (applied == null) {
            violations.add(new Violation(configuration, "the BOM " + bom + " is not applied.",
                    "Do not exclude it or remove it from this configuration."));
            return;
        }
        checkBomVersion(applied);
        collectManaged(applied);
        Set<String> declared = checkDirect(root);
        incoming.keySet().forEach(component -> checkVersion(component, declared));
    }

    Set<Violation> violations() {
        return violations;
    }

    /**
     * Returns the direct dependencies, as group:name, that the BOM does not list.
     */
    Set<String> unmanaged() {
        return unmanaged;
    }

    private boolean isBom(ResolvedComponentResult component) {
        ModuleVersionIdentifier id = component.getModuleVersion();
        return id != null && bom.startsWith(id.getGroup() + ":" + id.getName() + ":");
    }

    /**
     * A library that was published with a newer BOM brings that BOM along.
     */
    private void checkBomVersion(ResolvedComponentResult applied) {
        ModuleVersionIdentifier id = applied.getModuleVersion();
        String key = id.getGroup() + ":" + id.getName();
        if (!bom.equals(key + ":" + id.getVersion()) && !exempt.test(key)) {
            violations.add(new Violation(configuration, "the BOM " + bom + " is replaced by version " + id.getVersion()
                    + requiredBy(applied, id.getVersion()) + ".", "Update the BOM of this build to that version."));
        }
    }

    private void collectManaged(ResolvedComponentResult applied) {
        Deque<ResolvedComponentResult> platforms = new ArrayDeque<>(List.of(applied));
        Set<ResolvedComponentResult> seen = new HashSet<>(platforms);
        while (!platforms.isEmpty()) {
            for (DependencyResult edge : platforms.remove().getDependencies()) {
                if (edge.isConstraint() && edge.getRequested() instanceof ModuleComponentSelector selector) {
                    managed.computeIfAbsent(key(selector), name -> new TreeSet<>())
                            .add(version(selector.getVersionConstraint()));
                } else if (edge instanceof ResolvedDependencyResult imported && isPlatform(imported.getSelected())
                        && seen.add(imported.getSelected())) {
                    platforms.add(imported.getSelected());
                }
            }
        }
    }

    private Set<String> checkDirect(ResolvedComponentResult root) {
        Set<String> declared = new HashSet<>();
        for (DependencyResult edge : root.getDependencies()) {
            if (edge.isConstraint() || !(edge.getRequested() instanceof ModuleComponentSelector selector)
                    || !(edge instanceof ResolvedDependencyResult resolved) || isPlatform(resolved.getSelected())
                    || exempt.test(key(selector))) {
                continue;
            }
            Set<String> versions = managed.get(key(selector));
            if (versions == null) {
                unmanaged.add(key(selector));
            } else if (!selector.getVersion().isEmpty()) {
                declared.add(key(selector));
                violations.add(new Violation(configuration, selector.getDisplayName()
                        + " declares its own version, but the BOM sets " + String.join(" or ", versions) + ".",
                        "Remove the version, update the BOM, or add a reason to dependencyPolicy.bomExceptions."));
            }
        }
        return declared;
    }

    private void checkVersion(ResolvedComponentResult component, Set<String> declared) {
        if (!(component.getId() instanceof ModuleComponentIdentifier module)) {
            return;
        }
        String key = module.getGroup() + ":" + module.getModule();
        Set<String> versions = managed.getOrDefault(key, Set.of());
        if (versions.isEmpty() || versions.contains(module.getVersion()) || declared.contains(key) || exempt.test(key)
                || versions.stream().anyMatch(version -> version.isEmpty() || RANGE.matcher(version).matches())) {
            return;
        }
        violations.add(new Violation(configuration, key + " resolves to " + module.getVersion() + " instead of "
                + String.join(" or ", versions) + " from the BOM" + requiredBy(component, module.getVersion()) + ".",
                REMEDY));
    }

    private String requiredBy(ResolvedComponentResult component, String version) {
        List<String> names = incoming.get(component).stream()
                .filter(edge -> edge.getRequested() instanceof ModuleComponentSelector selector
                        && selector.getVersion().equals(version))
                .map(edge -> edge.getFrom().getId().getDisplayName()).distinct().sorted().toList();
        return names.isEmpty() ? "" : " (required by " + String.join(", ", names) + ")";
    }

    private static String key(ModuleComponentSelector selector) {
        return selector.getGroup() + ":" + selector.getModule();
    }

    private static String version(VersionConstraint constraint) {
        return List.of(constraint.getStrictVersion(), constraint.getRequiredVersion(), constraint.getPreferredVersion())
                .stream().filter(version -> !version.isEmpty()).findFirst().orElse("");
    }

    private static boolean isPlatform(ResolvedComponentResult component) {
        return component.getVariants().stream().map(variant -> variant.getAttributes())
                .anyMatch(attributes -> attributes.keySet().stream()
                        .filter(attribute -> attribute.getName().equals("org.gradle.category"))
                        .anyMatch(attribute -> String.valueOf(attributes.getAttribute(attribute)).endsWith("platform")));
    }
}
