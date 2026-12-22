# test-coverage

Reports test coverage and enforces an optional minimum.

- **Plugin ID:** `dev.gradle.toolkit.test-coverage` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** JaCoCo
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java'
    id 'dev.gradle.toolkit.test-coverage'
}

testCoverage {
    minimumLineCoverage = 0.80
}
```

## Configuration

In the `testCoverage` block:

| Property              | Type       | Default  | Meaning                                                           |
|-----------------------|------------|----------|-------------------------------------------------------------------|
| `minimumLineCoverage` | BigDecimal | none     | Least share of covered lines, from 0 to 1; `check` fails below it |
| `jacocoVersion`       | String     | `0.8.16` | JaCoCo version                                                    |

## Tasks

| Task                             | What it does                                                 |
|----------------------------------|--------------------------------------------------------------|
| `jacocoTestReport`               | Writes XML and HTML reports; part of `check`                 |
| `jacocoTestCoverageVerification` | Enforces the minimum; part of `check` when one is configured |

## Limits and prerequisites

- It takes effect when a Java plugin is applied. Without one, the build shows a warning. A repository with JaCoCo is
  needed.
- With a minimum, code without any tests counts as uncovered and fails `check`. Code without executable lines, such as
  interfaces, does not.
- Only the `test` task counts. Integration tests are not included.
