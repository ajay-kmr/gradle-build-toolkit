## ADDED Requirements

### Requirement: Dependency order
The workspace build tasks SHALL start a repository only after every selected repository it depends on has succeeded.

#### Scenario: Independent repositories
- GIVEN two repositories that do not depend on each other and more than one job
- WHEN `buildAll` runs
- THEN they SHALL be able to run at the same time

#### Scenario: Failure
- GIVEN the build of a repository fails
- WHEN other repositories have not started
- THEN they SHALL NOT start, and the task SHALL print the summary and fail

### Requirement: Selection
The build tasks SHALL be limited to the repositories named by `--only` or `WORKSPACE_ONLY`.

#### Scenario: Unknown name
- GIVEN a name that is not in the repository list
- WHEN a build task runs
- THEN it SHALL fail before anything is built

### Requirement: Setting precedence
An option SHALL win over the environment, and the environment over the settings file.

#### Scenario: Option and environment
- GIVEN `WORKSPACE_JOBS` is set and `--jobs` is given
- WHEN a build task runs
- THEN it SHALL use the value of `--jobs`

### Requirement: Commands in all repositories
`gitAll` and `execAll` SHALL run a command in each repository and continue after a failure.

#### Scenario: One repository fails
- GIVEN the command fails in one repository
- WHEN `gitAll` runs
- THEN the others SHALL still run, and the task SHALL fail at the end

### Requirement: Operating systems
The workspace tasks SHALL NOT need Bash, except to run `checks.sh` of repositories of type `script`.

#### Scenario: Workspace without script repositories
- GIVEN no repository of type `script`
- WHEN any workspace task runs on Windows
- THEN it SHALL NOT start Bash
