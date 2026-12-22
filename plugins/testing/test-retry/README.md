# test-retry

Retries failed tests, by default only in CI.

- **Plugin ID:** `dev.gradle.toolkit.test-retry` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** Gradle Test Retry
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java'
    id 'dev.gradle.toolkit.test-retry'
}

testRetries {
    maxRetries = 1
}
```

## Configuration

In the `testRetries` block:

| Property                 | Type    | Default                | Meaning                                                             |
|--------------------------|---------|------------------------|---------------------------------------------------------------------|
| `maxRetries`             | Integer | `2` in CI, `0` locally | How often to retry a failed test                                    |
| `maxFailures`            | Integer | `20`                   | Stop retrying once this many tests have failed                      |
| `failOnPassedAfterRetry` | Boolean | `false`                | Whether a test that passes only after a retry still fails the build |

## Limits and prerequisites

- It takes effect when the project has test tasks, such as those of a Java plugin. Otherwise the build shows a warning.
- The extension is named `testRetries`. The upstream `retry` block of each test task still works and takes precedence.
- Retries hide flaky tests. Set `failOnPassedAfterRetry` to find them.
