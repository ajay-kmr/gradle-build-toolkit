# Getting started

## Requirements

- JDK 21 to build the toolkit, and JDK 21 or later to run Gradle in projects that use it
- Network access to Maven Central and the Gradle Plugin Portal on the first build

## Build the toolkit

```bash
./gradlew build                  # everything, including functional tests
./gradlew :plugins:git:git-metadata:build   # one module
./gradlew printModuleInventory   # list modules
```

## Use a plugin

Until the toolkit is published, include it from source in the consumer's `settings.gradle`:

```groovy
pluginManagement {
    includeBuild('../gradle-build-toolkit')
}
```

Then apply a plugin in `build.gradle`:

```groovy
plugins {
    id 'dev.gradle.toolkit.java-application'
}
```

Once the toolkit is published, use the [`settings`](../plugins/conventions/settings/README.md) plugin instead of
`includeBuild`. It sets the toolkit version once for the whole build.

To use one set of approved dependency versions in all projects, see [enforcing a BOM](bom.md).

Coming from Maven? Define `install`, `verify` and other familiar names yourself with the
[`task-aliases`](../plugins/build/task-aliases/README.md) plugin, which the Java and Spring Boot conventions include.
With several modules, define them once in `settings.gradle` with the
[`settings`](../plugins/conventions/settings/README.md#task-aliases-for-all-projects) plugin.

The directories in `examples/` are complete builds that work this way. Each plugin's README lists its configuration,
tasks and limits. See the [plugin catalog](plugin-catalog.md) for all of them.

## Status

Every module is implemented and tested, but none is released. See
[compatibility](java-and-gradle-compatibility.md) for the versions it is tested with.
