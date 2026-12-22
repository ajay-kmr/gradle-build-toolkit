# build-plugins Specification

## Purpose

Define build cache, performance, reproducibility and compatibility capabilities for consumer builds.

## Requirements

### Requirement: Build cache configuration

The `build-cache` plugin SHALL be a settings plugin configuring the local cache and an optional remote cache. Remote
push SHALL be enabled only in CI and when opted in.

#### Scenario: Remote without credentials

- **WHEN** a remote URL is set without credentials
- **THEN** the cache is used anonymously and no credential is logged.

### Requirement: Build performance

The `build-performance` plugin SHALL write task durations and outcomes for the build to a report, and remain
configuration-cache compatible.

#### Scenario: Reused configuration

- **WHEN** the build runs from a reused configuration-cache entry
- **THEN** the report is still written for that run.

### Requirement: Build reproducibility

The `build-reproducibility` plugin SHALL configure archives with stable entry order, timestamps and permissions.

#### Scenario: Build twice

- **WHEN** the same sources are built in two directories
- **THEN** the archives are byte-identical.

### Requirement: Build compatibility

The `build-compatibility` plugin SHALL check the running Gradle and Java versions against configured ranges.

#### Scenario: Gradle too old

- **WHEN** Gradle is below the configured minimum
- **THEN** the build fails stating the current and required versions.

### Requirement: Task aliases

The `task-aliases` plugin SHALL let consumers run one or more tasks under another name, and predefine aliases for the
Maven phases that have a counterpart in the project. Consumers SHALL be able to replace or switch off the predefined
aliases. An existing task MUST NOT be replaced.

#### Scenario: Maven phase

- **WHEN** a consumer runs `install` in a Java project
- **THEN** `build` runs.

#### Scenario: Own alias

- **WHEN** a consumer defines an alias for two tasks and runs it
- **THEN** both tasks run.

#### Scenario: Failing test during deploy

- **WHEN** a test fails while `deploy` runs
- **THEN** nothing of that project is published.

#### Scenario: Nothing to deploy

- **WHEN** `deploy` runs in a project without a repository or publication
- **THEN** the build fails before any task runs and names the setting.

#### Scenario: Unsafe or impossible alias

- **WHEN** an alias has the name of an existing task, or combines `clean` with other tasks
- **THEN** the build fails and says what to do instead.
