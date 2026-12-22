# task-aliases

Runs Gradle tasks under names that the project chooses.

- **Plugin ID:** `dev.gradle.toolkit.task-aliases` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Custom utility plugin
- **Builds on:** Gradle tasks
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java'
    id 'dev.gradle.toolkit.task-aliases'
}

taskAliases {
    alias 'ci', 'check', 'assemble'
    alias 'start', ':app:run'
}
```

`./gradlew ci` then runs `check` and `assemble`. `./gradlew tasks` lists all aliases. The plugin adds none by itself.

## Example: Maven names

For a team that is used to Maven, copy what you need and change it to your liking:

```groovy
taskAliases {
    alias 'compile', 'classes'
    alias 'package', 'test', 'assemble'
    alias 'verify', 'build'
    alias 'install', 'build'              // or 'build', 'publishToMavenLocal' to fill ~/.m2 as Maven does
    alias 'deploy', 'build', 'publish'    // only in projects with a publishing plugin
}
```

`clean` and `test` have the same names in Gradle.

## Configuration

In the `taskAliases` block:

| Property               | Type                            | Default | Meaning                                                            |
|------------------------|---------------------------------|---------|--------------------------------------------------------------------|
| `alias name, tasks...` | method                          |         | Adds an alias for tasks, given by name or path, such as `:app:run` |
| `aliases`              | Map of String to List of String | empty   | The same as a map                                                  |

## Limits and prerequisites

- An alias that includes `publish` fails before anything runs if the project has no repository or publication. Gradle's
  own
  `publish` succeeds without uploading anything.
- An alias cannot replace an existing task.
- The tasks of an alias run in any order that their dependencies allow. Only publishing to a Maven repository always
  waits
  for `check` of the same project. With `--continue`, it also happens after a failed test.
- `clean` cannot be combined with other tasks in an alias, because Gradle could run it last. Use `./gradlew clean ci`.
- Options of a task, such as `--tests`, work only with the task itself. To skip tests, use `./gradlew ci -x test`.
- Names with a colon, such as `dependency:tree`, are not possible: Gradle reads them as a path.
- `java-application`, `java-library` and the Spring Boot conventions include this plugin, but define no aliases.
- Aliases in `taskAliases` belong to one project. To define them once for all projects, use the
  [`settings`](../../conventions/settings/README.md#task-aliases-for-all-projects) plugin.
