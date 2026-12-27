package dev.gradle.toolkit.multirepo.workspace

import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes

/** Reads test counts, findings and coverage from the reports of a build. */
class BuildReports {
    /** They run the same tests as 'test'. */
    private static final List<String> TASKS_BY_SPEED = ['fastTest', 'mediumTest', 'slowTest', 'verySlowTest']

    /** Adds up the JUnit reports below the directory, of all modules. Those changed since the time are counted as fresh. */
    static Map<String, Integer> tests(File directory, long since) {
        Map<String, Integer> all = [reports: 0, tests: 0, failed: 0, skipped: 0]
        Map<String, Integer> fresh = [reports: 0, tests: 0, failed: 0, skipped: 0]
        testReports(directory).each { file ->
            Map<String, Integer> counts = suite(file)
            if (!counts) return
            add(all, counts)
            if (file.lastModified() >= since) add(fresh, counts)
        }
        all + [fresh: fresh]
    }

    private static void add(Map<String, Integer> total, Map<String, Integer> counts) {
        total.reports++
        counts.each { name, value -> total[name] += value }
    }

    private static List<File> testReports(File directory) {
        List<File> result = []
        if (!directory.directory) return result
        Files.walkFileTree(directory.toPath(), new SimpleFileVisitor<Path>() {
            FileVisitResult preVisitDirectory(Path folder, BasicFileAttributes attributes) {
                String name = folder.fileName?.toString()
                if (folder == directory.toPath()) return FileVisitResult.CONTINUE
                if (name in ['.git', '.gradle', 'node_modules', 'src']) return FileVisitResult.SKIP_SUBTREE
                if (folder.parent.fileName?.toString() == 'build' && name != 'test-results') return FileVisitResult.SKIP_SUBTREE
                if (folder.parent.fileName?.toString() == 'test-results' && name in TASKS_BY_SPEED) return FileVisitResult.SKIP_SUBTREE
                FileVisitResult.CONTINUE
            }

            FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                if (file.fileName.toString() ==~ /TEST-.*\.xml/ && file.toString().replace('\\', '/').contains('/build/test-results/')) result << file.toFile()
                FileVisitResult.CONTINUE
            }

            FileVisitResult visitFileFailed(Path file, IOException error) { FileVisitResult.CONTINUE }
        })
        result
    }

    private static Map<String, Integer> suite(File file) {
        String line = file.withReader('UTF-8') { reader ->
            String text
            while ((text = reader.readLine()) != null && !text.contains('<testsuite ')) { }
            text
        }
        if (line == null) return null
        def number = { String name ->
            def match = line =~ / $name="([0-9]+)"/
            match.find() ? match.group(1) as int : 0
        }
        [tests: number('tests'), failed: number('failures') + number('errors'), skipped: number('skipped')]
    }

    /** The findings of Checkstyle, PMD and SpotBugs and the line coverage as text, '-' where there is no report. */
    static Map<String, String> quality(File directory, long since) {
        File reports = new File(directory, 'build/reports')
        [checkstyle: occurrences(files(reports, 'checkstyle', 'xml', since), '<error '),
         pmd       : occurrences(files(reports, 'pmd', 'xml', since), '<violation '),
         spotbugs  : spotbugs(files(reports, 'spotbugs', 'html', since)),
         coverage  : coverage(new File(reports, 'jacoco/test/jacocoTestReport.xml'), since)]
    }

    private static List<File> files(File reports, String tool, String extension, long since) {
        ((new File(reports, tool).listFiles() ?: []) as List<File>).findAll { it.name.endsWith('.' + extension) && it.lastModified() >= since }
    }

    private static String occurrences(List<File> files, String text) {
        files ? files.sum { it.getText('UTF-8').count(text) } as String : '-'
    }

    /** SpotBugs writes HTML only: the number is in the cell after 'Total Warnings'. */
    private static String spotbugs(List<File> files) {
        List<Integer> totals = files.collect {
            def match = it.getText('UTF-8') =~ /(?s)Total Warnings.*?<b>([0-9]+)<\/b>/
            match.find() ? match.group(1) as Integer : null
        }.findAll { it != null }
        totals ? totals.sum() as String : '-'
    }

    /** The last LINE counter of the JaCoCo report is the one of the whole repository. */
    private static String coverage(File report, long since) {
        if (!report.file || report.lastModified() < since) return '-'
        def match = report.getText('UTF-8') =~ /counter type="LINE" missed="([0-9]+)" covered="([0-9]+)"/
        Long missed = null, covered = null
        while (match.find()) { missed = match.group(1) as Long; covered = match.group(2) as Long }
        covered != null && missed + covered > 0 ? String.format(Locale.ROOT, '%.1f%%', 100d * covered / (missed + covered)) : '-'
    }

    /** The test counts in what Python unittest prints. */
    static Map<String, Integer> unittest(List<String> lines) {
        Map<String, Integer> total = [tests: 0, failed: 0, skipped: 0]
        lines.each { line ->
            def ran = line =~ /^Ran ([0-9]+) tests? in /
            if (ran.find()) total.tests += ran.group(1) as int
            if (!(line =~ /^(OK|FAILED) \(/)) return
            String result = line.replaceAll('expected failures=[0-9]+', '')
            def number = { String name ->
                def match = result =~ /$name=([0-9]+)/
                match.find() ? match.group(1) as int : 0
            }
            total.failed += number('failures') + number('errors') + number('unexpected successes')
            total.skipped += number('skipped')
        }
        total
    }
}
