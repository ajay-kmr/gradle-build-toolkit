package dev.gradle.toolkit.dependency.dependencyreport;

import org.gradle.api.artifacts.result.DependencyResult;
import org.gradle.api.artifacts.result.ResolvedComponentResult;
import org.gradle.api.artifacts.result.ResolvedDependencyResult;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Walks a resolved dependency graph.
 */
public final class ResolvedGraph {
    private ResolvedGraph() {
    }

    /**
     * Visits every edge once, starting at the root.
     */
    public static void visit(ResolvedComponentResult root, Consumer<DependencyResult> visitor) {
        Deque<ResolvedComponentResult> queue = new ArrayDeque<>();
        Set<Object> seen = new HashSet<>();
        queue.add(root);
        seen.add(root.getId());
        while (!queue.isEmpty()) {
            for (DependencyResult edge : queue.remove().getDependencies()) {
                visitor.accept(edge);
                if (edge instanceof ResolvedDependencyResult resolved && seen.add(resolved.getSelected().getId())) {
                    queue.add(resolved.getSelected());
                }
            }
        }
    }
}
