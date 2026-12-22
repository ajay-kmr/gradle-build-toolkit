# test-reporting

Summarizes test results in a file that tools can read.

- **Plugin ID:** `dev.gradle.toolkit.test-reporting` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** JUnit XML results of Gradle test tasks
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java'
    id 'dev.gradle.toolkit.test-reporting'
}
```

## Configuration

In the `testReporting` block:

| Property     | Type | Default                                   | Meaning               |
|--------------|------|-------------------------------------------|-----------------------|
| `outputFile` | File | `build/reports/test-summary/summary.json` | Where the task writes |

## Tasks

| Task          | What it does                                                                                                                     |
|---------------|----------------------------------------------------------------------------------------------------------------------------------|
| `testSummary` | Writes the number of tests passed, failed and skipped, and the names of failures; runs after every test task, even a failing one |

## Limits and prerequisites

- The summary covers every result in `build/test-results`, including those of test tasks that did not run this time.
- A test that was retried counts once per attempt.
