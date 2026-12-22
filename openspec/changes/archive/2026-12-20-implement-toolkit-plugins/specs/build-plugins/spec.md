# Spec Delta

## Purpose

Define build cache, performance, reproducibility and compatibility capabilities for consumer builds.

## ADDED Requirements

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
