# static-analysis

Analyzes compiled classes with SpotBugs.

- **Plugin ID:** `dev.gradle.toolkit.static-analysis` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** SpotBugs
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java'
    id 'dev.gradle.toolkit.static-analysis'
}

staticAnalysis {
    reportLevel = 'high'
}
```

## Configuration

In the `staticAnalysis` block:

| Property          | Type   | Default   | Meaning                                                              |
|-------------------|--------|-----------|----------------------------------------------------------------------|
| `effort`          | String | `default` | How thoroughly to analyze: `min`, `less`, `default`, `more` or `max` |
| `reportLevel`     | String | `medium`  | Least confidence to report: `low`, `medium` or `high`                |
| `excludeFilter`   | File   | none      | SpotBugs filter of bugs to ignore                                    |
| `spotbugsVersion` | String | `4.10.5`  | SpotBugs version                                                     |

## Tasks

| Task                         | What it does                                              |
|------------------------------|-----------------------------------------------------------|
| `spotbugsMain, spotbugsTest` | Analyze classes and write an HTML report; part of `check` |

## Limits and prerequisites

- It takes effect when a Java plugin is applied. Without one, the build shows a warning. A repository with SpotBugs is
  needed.
