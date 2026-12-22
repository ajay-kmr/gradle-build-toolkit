# settings

Sets one toolkit version, the dependency repositories, the BOM and task aliases for a whole build. Apply it in the
settings script.

- **Plugin ID:** `dev.gradle.toolkit.settings` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** Gradle plugin and dependency resolution management; settings-level scope
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```properties
# gradle.properties
toolkitRepositoryUrl=https://repo.example.com/maven
```

```groovy
// settings.gradle
pluginManagement {
    repositories {
        maven { url = providers.gradleProperty('toolkitRepositoryUrl').get() }
        gradlePluginPortal()
        mavenCentral()
    }
}

plugins {
    id 'dev.gradle.toolkit.settings' version '0.1.0-SNAPSHOT'
}
```

```groovy
// build.gradle: no version, in any project of the build
plugins {
    id 'dev.gradle.toolkit.java-library'
}
```

To upgrade the toolkit, change the version in `settings.gradle`.

## Configuration

In the `toolkitSettings` block of `settings.gradle`:

| Property               | Type                            | Default                         | Meaning                                                                         |
|------------------------|---------------------------------|---------------------------------|---------------------------------------------------------------------------------|
| `repositoryUrl`        | String                          | `toolkitRepositoryUrl` property | The organization's Maven repository for dependencies; without it, none is added |
| `useMavenCentral`      | Boolean                         | `true`                          | Whether to resolve dependencies from Maven Central too                          |
| `bom`                  | String                          | `toolkitBom` property           | The BOM that sets dependency versions, as `group:name:version`                  |
| `alias name, tasks...` | method                          |                                 | Adds a task alias to all projects, see below                                    |
| `aliases`              | Map of String to List of String | empty                           | The same as a map                                                               |

With `bom`, every Java project gets the BOM and the
[`dependency-policy`](../../dependency/dependency-policy/README.md) plugin, whose check fails if the BOM is not
followed.
See [enforcing a BOM](../../../docs/bom.md).

### Task aliases for all projects

```groovy
// settings.gradle
toolkitSettings {
    alias 'install', 'build'
    alias 'deploy', 'build', 'publish'
    alias 'start', ':app:run'
}
```

As with names on Gradle's command line, each task runs in every project that has it: `./gradlew deploy` builds all
modules and publishes those with a `publish` task. A project that has none of the tasks does not get the alias.

- A task that no project has is an error when the alias runs.
- A path has to start with a colon.
- A project can replace an alias by defining its own with the same name in its `taskAliases` block.
- Otherwise, the rules of [`task-aliases`](../../build/task-aliases/README.md) apply. Projects do not have to apply that
  plugin themselves.

### Credentials

If `internalUsername` is set, the repository is read with `internalUsername` and `internalPassword`, the same Gradle
properties that `maven-publishing` uses. Otherwise it is read anonymously.

## Limits and prerequisites

- This is a settings plugin. Apply it in `settings.gradle`, not `build.gradle`.
- The `pluginManagement` block is still needed: Gradle has to find this plugin before it can run it.
- Publishing with an alias waits for `check` of the same module only: a module can be published although the tests of
  another one fail. To prevent this, run `./gradlew build` first.
- With configuration on demand, a misspelled task in an alias may only cause a warning.
- A version that a build script gives explicitly wins.
- Other settings plugins, such as `build-cache`, need a version of their own in `settings.gradle`.
- By default, Gradle ignores these repositories in a project that declares its own.
- `bom` also switches on the other rules of `dependency-policy`: dynamic versions and snapshots become errors unless
  allowed.
- The version applies only to plugins from the toolkit, not the upstream plugins they wrap.
