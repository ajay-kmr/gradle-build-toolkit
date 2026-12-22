# Spec Delta

## ADDED Requirements

### Requirement: Project-independent workspace tool

The toolkit SHALL provide `tools/gradle-workspace/gradle-workspace.sh`, which builds, tests, cleans and runs the
repositories of a workspace in the order of its `repositories.conf`. Project-specific values SHALL come from the files
of the workspace and not from the tool.

#### Scenario: Build a workspace

- **WHEN** a user runs `build`
- **THEN** the toolkit that contains the tool is built and published to the workspace's local repository first
- **AND** the repositories are built in the listed order, stopping at the first failure.

#### Scenario: Workspace without a service

- **WHEN** no repository of type `service` is listed
- **THEN** `build`, `test` and `check` work, and `run` fails with an explanation.

### Requirement: Safe workspace selection

The tool SHALL NOT run a workspace command without a `workspace.conf`, and SHALL accept as local repository only a
hidden directory directly in the workspace that is not a symbolic link or a Git directory.

#### Scenario: Unsafe local repository

- **WHEN** `LOCAL_REPOSITORY` names a path outside the workspace, the workspace itself or a listed repository
- **THEN** every workspace command fails before anything is deleted.

### Requirement: Settings of a checkout

Settings kept with `config set` SHALL be stored with the workspace and not with the tool, and environment variables
SHALL win over them.

#### Scenario: Two workspaces use one toolkit

- **WHEN** a setting is kept in one workspace
- **THEN** it has no effect in the other.
