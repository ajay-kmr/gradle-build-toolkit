# Spec Delta

## Purpose

Define dependency governance: policy, locking, updates, reports, vulnerability scanning and licence compliance.

## ADDED Requirements

### Requirement: Dependency policy

The `dependency-policy` plugin SHALL check resolved dependencies against banned modules and forbidden dynamic or
snapshot versions.

#### Scenario: Banned transitive dependency

- **WHEN** a banned module arrives transitively
- **THEN** the failure names the module, version and configuration.

### Requirement: Dependency locking

The `dependency-locking` plugin SHALL activate Gradle dependency locking on resolvable classpaths with a configurable
lock mode.

#### Scenario: Lock drift

- **WHEN** a resolved version differs from the lock state
- **THEN** resolution fails until locks are regenerated explicitly.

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
