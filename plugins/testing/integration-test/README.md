# integration-test

Adds an integration test suite.

- **Plugin ID:** `dev.gradle.toolkit.integration-test` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** Gradle JVM test suites
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java'
    id 'dev.gradle.toolkit.integration-test'
}

dependencies {
    integrationTestImplementation 'org.testcontainers:testcontainers:1.21.3'
}
```

## Tasks

| Task              | What it does                                                       |
|-------------------|--------------------------------------------------------------------|
| `integrationTest` | Runs tests in `src/integrationTest`; part of `check`, after `test` |

## Limits and prerequisites

- It takes effect when a Java plugin is applied. Without one, the build shows a warning.
- The suite sees the project's main classes and everything in `testImplementation` and `testRuntimeOnly`, but not the
  classes in `src/test`.
- If unit tests fail, Gradle stops before the integration tests unless `--continue` is used.
