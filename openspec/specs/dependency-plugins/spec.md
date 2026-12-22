# dependency-plugins Specification

## Purpose

Define dependency governance: policy, locking, updates, reports, vulnerability scanning and licence compliance.

## Requirements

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

### Requirement: Dependency updates

The `dependency-updates` plugin SHALL report available newer versions through an explicit task and by default ignore
pre-release candidates.

#### Scenario: Only a release candidate is newer

- **WHEN** the only newer version is a release candidate
- **THEN** it is not reported as an update.

### Requirement: Dependency report

The `dependency-report` plugin SHALL write a deterministic JSON report of resolved components for configured classpaths.

#### Scenario: Unchanged dependencies

- **WHEN** the report is generated twice with the same dependencies
- **THEN** both files are identical.

### Requirement: Dependency security

The `dependency-security` plugin SHALL scan dependencies for known vulnerabilities through an explicit task with a
configurable CVSS failure threshold. It MUST NOT be part of `check` by default.

#### Scenario: Normal check

- **WHEN** a consumer runs `check`
- **THEN** no vulnerability database is downloaded.

### Requirement: License compliance

The `license-compliance` plugin SHALL report dependency licences and fail when a licence is not in the configured allow
list.

#### Scenario: Allow list not configured

- **WHEN** no allow list is set
- **THEN** the report is produced and no licence is rejected.

### Requirement: BOM enforcement

With a configured BOM, the `dependency-policy` plugin SHALL add it to every source set and fail its check when the BOM
is not followed. Exceptions SHALL need a reason. Published libraries MUST stay usable by consumers.

#### Scenario: Own version

- **WHEN** a project declares a version for a module of the BOM
- **THEN** the check fails naming the module and the version of the BOM.

#### Scenario: Version raised by another library

- **WHEN** a transitive dependency changes a version that the BOM or an imported BOM sets
- **THEN** the check fails naming the library that requires it.

#### Scenario: Dependency that is not listed

- **WHEN** a direct dependency is not in the BOM
- **THEN** the check warns, or fails if `failOnUnmanaged` is set.

#### Scenario: Exception without a reason

- **WHEN** an exception has a blank reason
- **THEN** the check fails.

#### Scenario: Library with another BOM version

- **WHEN** a library brings along a newer version of the BOM
- **THEN** the check fails naming that version and the library.
