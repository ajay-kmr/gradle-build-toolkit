## Why
`gradlew gitAll --help` shows the options of Gradle and not those of the task.

## What Changes
- The help of each workspace task has examples.
- The start scripts written by the task `wrapper` show the help of a task for `gradlew <task> --help`.

## Capabilities
### New Capabilities
- `workspace-task-help`: options and examples of the workspace tasks on the command line.

## Impact
`gradlew --help` is unchanged. A build with a `workspace` block gets this when its task `wrapper` runs.
