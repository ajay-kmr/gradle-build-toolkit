# project-report

Reports the structure of a project without resolving dependencies.

- **Plugin ID:** `dev.gradle.toolkit.project-report` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** Gradle reporting APIs
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.project-report'
}
```

## Configuration

In the `projectReport` block:

| Property     | Type | Default                            | Meaning               |
|--------------|------|------------------------------------|-----------------------|
| `outputFile` | File | `build/reports/project/project.md` | Where the task writes |

## Tasks

| Task            | What it does                                                           |
|-----------------|------------------------------------------------------------------------|
| `projectReport` | Writes coordinates, modules, declared dependencies and applied plugins |

## Limits and prerequisites

- Nothing is resolved, so it works offline. For resolved versions, use `dependency-report`.
- Plugins are listed by class, because Gradle does not expose the IDs they were applied with.
