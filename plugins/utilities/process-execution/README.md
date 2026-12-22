# process-execution

Makes the process task type available by its simple name.

- **Plugin ID:** `dev.gradle.toolkit.process-execution` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** Gradle ExecOperations
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.process-execution'
}

tasks.register('nodeVersion', RunProcess) {
    executable = 'node'
    arguments = ['--version']
}
```

## Configuration

| Property           | Type                    | Default           | Meaning                                                           |
|--------------------|-------------------------|-------------------|-------------------------------------------------------------------|
| `executable`       | String                  | required          | Name or path of the executable                                    |
| `arguments`        | List of String          | empty             | Literal arguments; no shell interprets them                       |
| `environment`      | Map of String to String | empty             | Variables added to the environment                                |
| `workingDirectory` | Directory               | project directory | Where the process runs                                            |
| `timeoutSeconds`   | Long                    | `300`             | How long it may run before it and its children are stopped        |
| `allowedExitCodes` | Set of Integer          | `[0]`             | Exit codes that count as success                                  |
| `outputFile`       | File                    | none              | Where to write standard output; otherwise it is logged at the end |

## Tasks

| Task                | What it does                       |
|---------------------|------------------------------------|
| `RunProcess (type)` | Runs `executable` with `arguments` |

## Limits and prerequisites

- The plugin registers no tasks. Register `RunProcess` yourself; the configuration above is for each task.
- The task always runs, because Gradle cannot know what else the process reads.
- Errors name the executable but not its arguments, which may hold secrets. Values in `environment` are stored in the
  configuration cache if they are set while configuring; pass secrets from `providers.environmentVariable`.
