# Spec Delta

## REMOVED Requirements

### Requirement: Task aliases

**Reason**: It predefined aliases for Maven phases. Which names to use is the decision of the consumer.

**Migration**: Define the names in the `taskAliases` block. The README of `task-aliases` has the mapping to copy.

## ADDED Requirements

### Requirement: Configured task aliases

The `task-aliases` plugin SHALL let consumers run one or more tasks under another name that they configure. It MUST NOT
define aliases by itself or replace an existing task.

#### Scenario: No configuration

- **WHEN** a consumer applies the plugin without configuring it
- **THEN** the project has no additional tasks.

#### Scenario: Own alias

- **WHEN** a consumer defines an alias for two tasks and runs it
- **THEN** both tasks run.

#### Scenario: Failing test before publishing

- **WHEN** an alias runs `build` and `publish`, and a test fails
- **THEN** nothing of that project is published.

#### Scenario: Nothing to publish

- **WHEN** an alias that includes `publish` runs in a project without a repository or publication
- **THEN** the build fails before any task runs and names the setting.

#### Scenario: Unsafe or impossible alias

- **WHEN** an alias has the name of an existing task, or combines `clean` with other tasks
- **THEN** the build fails and says what to do instead.
