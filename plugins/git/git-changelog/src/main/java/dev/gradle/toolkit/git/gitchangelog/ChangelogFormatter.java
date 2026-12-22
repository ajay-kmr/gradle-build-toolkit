package dev.gradle.toolkit.git.gitchangelog;

import dev.gradle.toolkit.gitutils.GitCommit;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Groups commits by Conventional Commit type.
 */
final class ChangelogFormatter {
    private static final Pattern CONVENTIONAL =
            Pattern.compile("(?<type>[A-Za-z]+)(?:\\((?<scope>[^)]+)\\))?(?<breaking>!)?: +(?<text>.+)");
    private static final Pattern BREAKING_FOOTER = Pattern.compile("(?m)^BREAKING[ -]CHANGE: ");
    private static final Map<String, String> HEADINGS = new LinkedHashMap<>();

    static {
        HEADINGS.put("breaking", "Breaking changes");
        HEADINGS.put("feat", "Features");
        HEADINGS.put("fix", "Fixes");
        HEADINGS.put("perf", "Performance");
        HEADINGS.put("revert", "Reverts");
        HEADINGS.put("docs", "Documentation");
        HEADINGS.put("refactor", "Refactoring");
        HEADINGS.put("test", "Tests");
        HEADINGS.put("build", "Build");
        HEADINGS.put("ci", "CI");
        HEADINGS.put("style", "Style");
        HEADINGS.put("chore", "Chores");
        HEADINGS.put("other", "Other");
    }

    private ChangelogFormatter() {
    }

    static String format(String title, List<GitCommit> commits) {
        Map<String, List<String>> groups = new LinkedHashMap<>();
        HEADINGS.keySet().forEach(type -> groups.put(type, new ArrayList<>()));
        for (GitCommit commit : commits) {
            Matcher m = CONVENTIONAL.matcher(commit.subject());
            String type = m.matches() ? m.group("type").toLowerCase(Locale.ROOT) : "other";
            String text;
            if (!m.matches() || !HEADINGS.containsKey(type)) {
                type = "other";
                text = commit.subject();
            } else {
                text = (m.group("scope") == null ? "" : "**" + m.group("scope") + ":** ") + m.group("text");
            }
            boolean breaking = m.matches() && m.group("breaking") != null
                    || BREAKING_FOOTER.matcher(commit.message()).find();
            groups.get(breaking ? "breaking" : type).add("- " + text + " (" + commit.shortId() + ")");
        }
        StringBuilder result = new StringBuilder("# ").append(title).append('\n');
        groups.forEach((type, lines) -> {
            if (!lines.isEmpty()) {
                result.append("\n## ").append(HEADINGS.get(type)).append("\n\n");
                lines.forEach(line -> result.append(line).append('\n'));
            }
        });
        return commits.isEmpty() ? result.append("\nNo changes.\n").toString() : result.toString();
    }
}
