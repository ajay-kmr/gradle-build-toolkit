# dependency-updates

Reports newer dependency versions with the Gradle Versions Plugin.

- **Plugin ID:** `dev.gradle.toolkit.dependency-updates` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** Gradle Versions Plugin
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java'
    id 'dev.gradle.toolkit.dependency-updates'
}
```

## Configuration

In the `dependencyUpdateChecks` block:

| Property             | Type    | Default | Meaning                                               |
|----------------------|---------|---------|-------------------------------------------------------|
| `includePreReleases` | Boolean | `false` | Whether to report pre-releases as updates of releases |

## Tasks

| Task                | What it does                                                              |
|---------------------|---------------------------------------------------------------------------|
| `dependencyUpdates` | Reports available updates on the console and in `build/dependencyUpdates` |

## Limits and prerequisites

- **Configuration cache exception:** the upstream plugin cannot support it. Running the task discards the cache entry;
  other builds are unaffected, and the task is not part of `check` or `build`.
- The extension is named `dependencyUpdateChecks`, because `dependencyUpdates` is the task.
- Network access to the repositories is needed. Nothing is changed in the project.
