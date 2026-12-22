# Testing and Publishing Specification

## Purpose

Define the test layers, quality gates, versioning, compatibility policy and release expectations that toolkit modules
meet before consumers use them.

## Requirements

### Requirement: Test layers

Implemented public behavior SHALL be covered by the applicable layers: unit, plugin functional, integration,
compatibility, configuration cache and publication.

#### Scenario: Complete a focused plugin

- **WHEN** a focused plugin is declared implemented
- **THEN** its library logic has unit tests and its observable behavior has TestKit functional tests.

#### Scenario: Verify compatibility, caching and publication

- **WHEN** a module is prepared for release
- **THEN** supported Gradle/JDK versions are tested with TestKit or a CI matrix
- **AND** configuration-cache storage and reuse are tested across invocations
- **AND** publication is tested with a local Maven repository or test consumer.

### Requirement: Quality gates

A change SHALL be complete only when all module tests pass and formatting, static analysis and documentation checks have
been applied consistently.

#### Scenario: A module test fails

- **WHEN** any module test fails
- **THEN** the change is not treated as complete.

### Requirement: Hermetic tests

Tests MUST NOT depend on local Git state, credentials, the home directory or the network unless they explicitly model
them.

#### Scenario: Test Git behavior

- **WHEN** a test needs a Git repository
- **THEN** it creates a temporary repository fixture rather than reading the toolkit's own checkout.

### Requirement: Common version and semantic versioning

All modules SHALL initially share one toolkit version that follows semantic versioning: major for breaking public
changes, minor for compatible features, patch for compatible fixes. Independent versioning requires a demonstrated need
and a migration plan.

#### Scenario: Rename a public extension property

- **WHEN** a release removes or renames a public extension property
- **THEN** the toolkit's major version is incremented.

### Requirement: Public compatibility surface

Plugin IDs, extension property names and documented task behavior SHALL be treated as public compatibility surfaces.

#### Scenario: Change documented task behavior

- **WHEN** a change alters documented task behavior incompatibly
- **THEN** it is classified as breaking and described in the release notes.

### Requirement: Declared compatibility

Each release SHALL declare its supported Gradle versions, Java runtime and toolchain requirements, and upstream plugin
or library constraints. The minimum and primary supported Gradle versions SHALL be tested before release.

#### Scenario: Prepare a release

- **WHEN** a release candidate is validated
- **THEN** its tests pass on the minimum and the primary supported Gradle versions.

### Requirement: Release notes

Every published version SHALL be accompanied by release notes and compatibility declarations, including relevant
upstream security updates.

#### Scenario: Read about a published version

- **WHEN** a consumer considers upgrading to a published version
- **THEN** its changes and supported Gradle/JDK versions are documented.

### Requirement: Internal repository publication

Plugin artifacts, plugin marker artifacts and shared library artifacts SHALL be publishable to an internal
Maven-compatible repository.

#### Scenario: Resolve a published plugin

- **WHEN** a consumer configures the internal repository and applies a toolkit plugin by ID and version in its `plugins`
  block
- **THEN** Gradle resolves the plugin through its marker artifact, together with its shared library dependencies.

### Requirement: Credential handling

Repository and signing credentials SHALL be supplied through secure environment or CI mechanisms and MUST NOT be
committed to source control.

#### Scenario: Publish without credentials

- **WHEN** publication is requested and credentials are absent
- **THEN** it fails with a message naming the missing credential configuration, without printing any secret.

### Requirement: Release validation sequence

A release SHALL validate version consistency, run the quality gates, publish to a staging or test repository where
available, and verify consumer resolution before the approved release is published.

#### Scenario: Consumer verification fails

- **WHEN** a test consumer cannot resolve or apply the staged artifacts
- **THEN** the release is not published.

### Requirement: Continuous integration pipeline

The repository SHALL contain a Jenkins pipeline that validates the specifications and runs the full build for every
branch. It SHALL publish only from `main`, only after both succeed, and only when a repository is configured.
Credentials MUST come from the Jenkins credential store.

#### Scenario: Feature branch

- **WHEN** a branch other than `main` is built
- **THEN** specifications and tests are checked and nothing is published.

#### Scenario: Failing test on main

- **WHEN** a test fails on `main`
- **THEN** nothing is published.

## Test layer overview

| Layer       | Covers                                         | Tools             |
|-------------|------------------------------------------------|-------------------|
| Unit        | Library logic, parsers, validators, models     | JUnit 5           |
| Functional  | Plugin application, extensions, tasks, outputs | TestKit, JUnit 5  |
| Integration | Plugins, tools, filesystems, processes         | TestKit, fixtures |

## Status

Every plugin has TestKit functional tests that include configuration-cache reuse, except for the declared exceptions.
All
modules can be published with `toolkitPublishUrl`. The repository endpoint, credential mechanism, signing policy and
supported version matrix are open decisions listed in `openspec/project.md`. No CI pipeline enforces the quality gates.
