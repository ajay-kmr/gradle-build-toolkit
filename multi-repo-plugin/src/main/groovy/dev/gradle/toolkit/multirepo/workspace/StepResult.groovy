package dev.gradle.toolkit.multirepo.workspace

/** What one step did in one repository. Counts are null for a step that runs no tests. */
class StepResult {
    String name
    String step
    boolean ok
    String note = ''
    long seconds
    Integer tests
    Integer failed
    Integer skipped
    /** Findings and coverage as text, null for a step that does not check them. */
    Map<String, String> quality

    static String duration(long seconds) { seconds >= 60 ? String.format('%dm%02ds', seconds.intdiv(60), seconds % 60) : seconds + 's' }
}
