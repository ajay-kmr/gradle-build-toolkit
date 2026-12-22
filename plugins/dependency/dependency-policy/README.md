# dependency-policy

Checks resolved dependencies against a policy.

- **Plugin ID:** `dev.gradle.toolkit.dependency-policy` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Custom utility plugin
- **Builds on:** Gradle resolution APIs
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java'
    id 'dev.gradle.toolkit.dependency-policy'
}

dependencyPolicy {
    bannedModules = ['log4j:log4j', 'commons-logging:*']
}
```

## Configuration

In the `dependencyPolicy` block:

| Property               | Type                    | Default                                | Meaning                                                                                  |
|------------------------|-------------------------|----------------------------------------|------------------------------------------------------------------------------------------|
| `bannedModules`        | List of String          | empty                                  | Banned `group:name` or `group:name:version`; `*` matches any characters                  |
| `allowDynamicVersions` | Boolean                 | `false`                                | Whether `1.+`, `latest.release` and ranges may be requested                              |
| `allowSnapshots`       | Boolean                 | `false`                                | Whether snapshot versions may be used                                                    |
| `configurations`       | List of String          | `compileClasspath`, `runtimeClasspath` | Configurations to check                                                                  |
| `bom`                  | String                  | `toolkitBom` property                  | BOM that sets dependency versions, as `group:name:version`                               |
| `bomExceptions`        | Map of String to String | empty                                  | Reasons why modules may differ from the BOM, by `group:name`; `*` matches any characters |
| `failOnUnmanaged`      | Boolean                 | `false`                                | Whether a direct dependency that the BOM does not list is an error instead of a warning  |

With `bom`, the BOM is added to every source set, and the check fails if a project declares its own version for a module
of the BOM or uses another version than the BOM sets. See [enforcing a BOM](../../../docs/bom.md).

## Tasks

| Task                    | What it does                                               |
|-------------------------|------------------------------------------------------------|
| `checkDependencyPolicy` | Checks direct and transitive dependencies; part of `check` |

## Limits and prerequisites

- It takes effect when a Java plugin is applied. Without one, the build shows a warning.
- A banned module without a group, such as `commons-logging`, is an error. Use `*:commons-logging` for any group.
- The BOM is also used for tests and annotation processors, but only `configurations` are checked.
- The warning about unlisted dependencies is not repeated while the task is up to date. The report keeps it.
- Dynamic versions requested by a third-party module count too.
