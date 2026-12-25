# Add Multi-Repository Execution Gradle Plugin

## Why
Developers working across related local repositories repeatedly run the same Gradle, shell, and Git commands in each repository. A Gradle plugin can centralize repository configuration and provide consistent orchestration and failure reporting.

## What Changes
- Add a Groovy Gradle plugin with ID `dev.gradle.toolkit.multi-repo`.
- Add named and path-only repository configuration.
- Add standalone Gradle, shell, structured Git, and raw Git execution tasks.
- Add named execution plans and an aggregate run task.
- Add sequential execution, task pre-checking, timeouts, failure policies, and summary reporting.
- Add OpenSpec capability documentation and Gradle TestKit coverage.

## Impact
A new plugin component is added under `gradle-build-toolkit`. The plugin invokes external processes and does not load target builds into the host Gradle process.
