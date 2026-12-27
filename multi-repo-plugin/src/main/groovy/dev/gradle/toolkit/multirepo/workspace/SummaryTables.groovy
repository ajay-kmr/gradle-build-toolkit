package dev.gradle.toolkit.multirepo.workspace

/** The tables that end a run. */
class SummaryTables {
    private static final String LINE = '-' * 100

    static List<String> steps(List<StepResult> rows, boolean success, int jobs, long elapsedSeconds) {
        String format = '%-34s %-8s %7s %7s %7s %7s %8s  %s'
        def row = { Object... cells -> String.format(format, cells) }
        List<StepResult> tested = rows.findAll { it.tests != null }
        int tests = tested.sum(0) { it.tests } as int, failed = tested.sum(0) { it.failed } as int, skipped = tested.sum(0) { it.skipped } as int
        List<String> lines = ['', 'Summary', LINE, row('REPOSITORY', 'STEP', 'TESTS', 'PASSED', 'FAILED', 'SKIPPED', 'TIME', 'STATUS'), LINE]
        rows.each {
            boolean counted = it.tests != null
            lines << row(it.name, it.step, counted ? it.tests : '-', counted ? it.tests - it.failed - it.skipped : '-',
                    counted ? it.failed : '-', counted ? it.skipped : '-', StepResult.duration(it.seconds),
                    (it.ok ? 'OK' : 'FAILED') + (it.note ? " (${it.note})" : ''))
        }
        lines += [LINE, row("TOTAL (${rows.size()} steps)".toString(), '', tests, tests - failed - skipped, failed, skipped,
                            StepResult.duration(rows.sum(0L) { it.seconds } as long), success ? 'SUCCESS' : 'FAILED'), LINE]
        // The total adds up the steps, some of which ran at the same time.
        if (jobs > 1) lines << "Elapsed time: ${StepResult.duration(elapsedSeconds)}, with up to $jobs repositories at the same time".toString()
        lines + quality(rows)
    }

    private static List<String> quality(List<StepResult> rows) {
        List<StepResult> checked = rows.findAll { it.quality }
        if (!checked) return []
        String format = '%-34s %-8s %10s %7s %9s %9s'
        def row = { Object... cells -> String.format(format, cells) }
        def total = { String tool -> checked.sum(0) { it.quality[tool] == '-' ? 0 : it.quality[tool] as int } }
        ['', 'Code quality (findings, and the lines the tests cover)', LINE,
         row('REPOSITORY', 'STEP', 'CHECKSTYLE', 'PMD', 'SPOTBUGS', 'COVERAGE'), LINE] +
                checked.collect { row(it.name, it.step, it.quality.checkstyle, it.quality.pmd, it.quality.spotbugs, it.quality.coverage) } +
                [LINE, row("TOTAL (${checked.size()} steps)".toString(), '', total('checkstyle'), total('pmd'), total('spotbugs'), ''), LINE]
    }

    /** One row per repository: its name, its branch and what a command did in it. */
    static List<String> commands(String title, List<Map<String, String>> rows) {
        String format = '%-34s %-28s %s'
        int failed = rows.count { it.result == 'FAILED' } as int
        ['', 'Summary: ' + title, LINE, String.format(format, 'REPOSITORY', 'BRANCH', 'RESULT'), LINE] +
                rows.collect { String.format(format, it.name, it.branch, it.result + (it.note ? " (${it.note})" : '')) } +
                [LINE, failed ? "Overall status: FAILED in $failed of ${rows.size()} repositories".toString() : 'Overall status: SUCCESS']
    }
}
