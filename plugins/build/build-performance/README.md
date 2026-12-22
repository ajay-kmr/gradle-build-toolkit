# build-performance

Records how long each task takes.

- **Plugin ID:** `dev.gradle.toolkit.build-performance` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Custom utility plugin
- **Builds on:** Gradle build events
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.build-performance'
}
```

## Limits and prerequisites

- After every build, `build/reports/build-performance/tasks.json` in the root project lists each task with its outcome
  and duration, slowest first.
- Applying it in one project covers the whole build. The report of the previous build is replaced.
- Tasks run in parallel, so their total is usually longer than the build.
- Configuration time is not measured. Use `--profile` or a Build Scan for that.
