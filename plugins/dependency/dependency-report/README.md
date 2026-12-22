# dependency-report

Reports resolved dependencies in a stable format.

- **Plugin ID:** `dev.gradle.toolkit.dependency-report` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** Gradle resolution results
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java'
    id 'dev.gradle.toolkit.dependency-report'
}

dependencyReport {
    configurations = ['runtimeClasspath']
}
```

## Configuration

In the `dependencyReport` block:

| Property         | Type           | Default                                        | Meaning                  |
|------------------|----------------|------------------------------------------------|--------------------------|
| `configurations` | List of String | `compileClasspath`, `runtimeClasspath`         | Configurations to report |
| `outputFile`     | File           | `build/reports/dependencies/dependencies.json` | Where the task writes    |

## Tasks

| Task                   | What it does                                                      |
|------------------------|-------------------------------------------------------------------|
| `dependencyReportJson` | Writes group, name, version and whether each dependency is direct |

## Limits and prerequisites

- The task resolves dependencies, so repositories must be reachable or cached. Unresolved dependencies are errors.
- For declared dependencies without resolving them, use `project-report`.
