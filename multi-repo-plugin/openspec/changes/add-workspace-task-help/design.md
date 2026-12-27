## Context
Gradle answers `--help` in its launcher, before settings and plugins are loaded. Only the start scripts run earlier.

## Decisions
- The scripts start `help --task <task>`, which already lists the options with their descriptions.
- The plugin changes the scripts after the task `wrapper`, so that an update of Gradle keeps the change.
- The examples are part of the description only if `help` is requested, because the lists of tasks show the whole description.

## Risks
- A future Gradle version can write other scripts. The task `wrapper` then warns and leaves them as they are.
