package dev.gradle.toolkit.dependency.dependencyreport;

import dev.gradle.toolkit.fileutils.TextFiles;
import dev.gradle.toolkit.jsonutils.Json;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.artifacts.component.ModuleComponentIdentifier;
import org.gradle.api.artifacts.component.ProjectComponentIdentifier;
import org.gradle.api.artifacts.result.DependencyResult;
import org.gradle.api.artifacts.result.ResolvedComponentResult;
import org.gradle.api.artifacts.result.ResolvedDependencyResult;
import org.gradle.api.artifacts.result.UnresolvedDependencyResult;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Writes resolved components as sorted JSON.
 */
@DisableCachingByDefault(because = "Writing a small file is faster than loading it from the cache")
public abstract class GenerateDependencyReport extends DefaultTask {
    /**
     * The resolved graphs by configuration name.
     */
    @Input
    public abstract MapProperty<String, ResolvedComponentResult> getRoots();

    /**
     * The file to write.
     */
    @OutputFile
    public abstract RegularFileProperty getOutputFile();

    /**
     * Writes the report.
     */
    @TaskAction
    public void write() throws IOException {
        Map<String, Object> report = new TreeMap<>();
        Set<String> unresolved = new TreeSet<>();
        getRoots().get().forEach((name, root) -> report.put(name, components(root, unresolved)));
        if (!unresolved.isEmpty()) {
            throw new GradleException("Cannot report unresolved dependencies: " + String.join(", ", unresolved));
        }
        TextFiles.write(getOutputFile().get().getAsFile().toPath(), Json.format(report));
    }

    private static List<Object> components(ResolvedComponentResult root, Set<String> unresolved) {
        Map<String, Map<String, Object>> components = new TreeMap<>();
        ResolvedGraph.visit(root, edge -> {
            if (edge instanceof UnresolvedDependencyResult missing) {
                unresolved.add(missing.getAttempted().getDisplayName());
            } else if (edge instanceof ResolvedDependencyResult resolved && resolved.getSelected() != root) {
                boolean direct = isFrom(root, edge) && !edge.isConstraint();
                Map<String, Object> component = components.computeIfAbsent(
                        resolved.getSelected().getId().getDisplayName(), key -> describe(resolved.getSelected()));
                component.merge("direct", direct, (a, b) -> (Boolean) a || (Boolean) b);
            }
        });
        return new ArrayList<>(components.values());
    }

    private static boolean isFrom(ResolvedComponentResult root, DependencyResult edge) {
        return edge.getFrom().getId().equals(root.getId());
    }

    private static Map<String, Object> describe(ResolvedComponentResult component) {
        Map<String, Object> values = new LinkedHashMap<>();
        if (component.getId() instanceof ModuleComponentIdentifier module) {
            values.put("group", module.getGroup());
            values.put("name", module.getModule());
            values.put("version", module.getVersion());
        } else if (component.getId() instanceof ProjectComponentIdentifier project) {
            values.put("project", project.getBuildTreePath());
        } else {
            values.put("name", component.getId().getDisplayName());
        }
        values.put("direct", false);
        return values;
    }
}
