package dev.gradle.toolkit.build.buildperformance;

import dev.gradle.toolkit.fileutils.TextFiles;
import dev.gradle.toolkit.jsonutils.Json;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.services.BuildService;
import org.gradle.api.services.BuildServiceParameters;
import org.gradle.tooling.events.FinishEvent;
import org.gradle.tooling.events.OperationCompletionListener;
import org.gradle.tooling.events.task.TaskFailureResult;
import org.gradle.tooling.events.task.TaskFinishEvent;
import org.gradle.tooling.events.task.TaskOperationResult;
import org.gradle.tooling.events.task.TaskSkippedResult;
import org.gradle.tooling.events.task.TaskSuccessResult;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Collects task results and writes them when the build ends.
 */
public abstract class TaskTimings
        implements BuildService<TaskTimings.Parameters>, OperationCompletionListener, AutoCloseable {
    /**
     * The parameters of the service.
     */
    public interface Parameters extends BuildServiceParameters {
        /**
         * The file to write.
         */
        RegularFileProperty getReportFile();
    }

    private record Timing(String task, String outcome, long milliseconds) {
    }

    private final Queue<Timing> timings = new ConcurrentLinkedQueue<>();

    @Override
    public void onFinish(FinishEvent event) {
        if (event instanceof TaskFinishEvent finished) {
            TaskOperationResult result = finished.getResult();
            timings.add(new Timing(finished.getDescriptor().getTaskPath(), outcome(result),
                    result.getEndTime() - result.getStartTime()));
        }
    }

    private static String outcome(TaskOperationResult result) {
        if (result instanceof TaskFailureResult) {
            return "failed";
        }
        if (result instanceof TaskSkippedResult) {
            return "skipped";
        }
        if (result instanceof TaskSuccessResult success && success.isFromCache()) {
            return "from-cache";
        }
        return result instanceof TaskSuccessResult success && success.isUpToDate() ? "up-to-date" : "executed";
    }

    @Override
    public void close() throws IOException {
        List<Timing> sorted = new ArrayList<>(timings);
        sorted.sort(Comparator.comparingLong(Timing::milliseconds).reversed().thenComparing(Timing::task));
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("totalTaskMilliseconds", sorted.stream().mapToLong(Timing::milliseconds).sum());
        report.put("tasks", sorted.stream().map(timing -> {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("task", timing.task());
            entry.put("outcome", timing.outcome());
            entry.put("milliseconds", timing.milliseconds());
            return entry;
        }).toList());
        TextFiles.write(getParameters().getReportFile().get().getAsFile().toPath(), Json.format(report));
    }
}
