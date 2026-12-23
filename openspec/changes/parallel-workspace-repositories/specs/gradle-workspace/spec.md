# Spec Delta

## ADDED Requirements

### Requirement: Independent repositories at the same time

The tool SHALL run Gradle in up to `WORKSPACE_JOBS` repositories at the same time, and SHALL start a repository only
after every repository it needs has finished. With `WORKSPACE_JOBS=1` it SHALL run them in the listed order.

#### Scenario: Independent repositories

- **WHEN** two repositories do not need each other and `WORKSPACE_JOBS` is at least 2
- **THEN** they run at the same time.

#### Scenario: Dependent repository

- **WHEN** a Gradle file of a repository names one that is listed before it
- **THEN** it starts after that one has finished.

#### Scenario: Failure

- **WHEN** a repository fails while others run
- **THEN** the others are finished, nothing new starts, and the command fails and names the repository.

#### Scenario: Interruption

- **WHEN** the tool is interrupted
- **THEN** everything it started ends.
