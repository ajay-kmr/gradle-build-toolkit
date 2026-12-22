# Spec Delta

## ADDED Requirements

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
