# Spec Delta

## MODIFIED Requirements

### Requirement: Dependency policy

The `dependency-policy` plugin SHALL check resolved dependencies against banned modules and forbidden dynamic or
snapshot versions. A banned module that is not `group:name` or `group:name:version` SHALL be an error.

#### Scenario: Banned transitive dependency

- **WHEN** a banned module arrives transitively
- **THEN** the failure names the module, version and configuration.

#### Scenario: Pattern without a group

- **WHEN** `bannedModules` contains only a module name
- **THEN** the check fails and shows the expected form.

### Requirement: Dependency locking

The `dependency-locking` plugin SHALL activate Gradle dependency locking on resolvable classpaths with a configurable
lock mode. It SHALL reject unknown configuration names, and warn when nothing is locked because the lock file is
missing.

#### Scenario: Lock drift

- **WHEN** a resolved version differs from the lock state
- **THEN** resolution fails until locks are regenerated explicitly.

#### Scenario: Missing lock file

- **WHEN** the mode is not strict and no lock file exists
- **THEN** the build warns and names the command that creates it.

#### Scenario: Misspelled configuration

- **WHEN** `configurations` contains a name the project does not have
- **THEN** the build fails naming it.
