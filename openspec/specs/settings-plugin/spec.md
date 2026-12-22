# settings-plugin Specification

## Purpose

Define how a consumer build sets one toolkit version and its dependency repositories in a single place.

## Requirements

### Requirement: One toolkit version per build

The `settings` plugin SHALL be a settings plugin that gives every toolkit plugin requested without a version its own
version. An explicitly requested version MUST win, and plugins outside the toolkit MUST NOT be affected.

#### Scenario: Plugin without a version

- **WHEN** a build script applies a toolkit plugin without a version
- **THEN** it resolves to the version of the `settings` plugin.

#### Scenario: Plugin already loaded by a parent project

- **WHEN** a subproject applies a toolkit plugin that a plugin of the root project brought along
- **THEN** the build succeeds.

#### Scenario: Explicit version

- **WHEN** a build script gives a version for a toolkit plugin
- **THEN** that version is used.

### Requirement: Dependency repositories

The `settings` plugin SHALL add the configured organization repository, if any, and Maven Central unless disabled, to
the repositories that projects resolve dependencies from. It SHALL use credentials only when they are provided and MUST
NOT log them.

#### Scenario: Organization repository only

- **WHEN** a repository URL is set and Maven Central is disabled
- **THEN** dependencies resolve from that repository only.

#### Scenario: No credentials

- **WHEN** no user name is provided
- **THEN** the repository is read anonymously.

### Requirement: One BOM per build

With a configured BOM, the `settings` plugin SHALL apply it and its check to every Java project of the build. Without
one, it MUST NOT add a dependency policy.

#### Scenario: Project that does not mention the BOM

- **WHEN** `bom` is set in `settings.gradle` and a Java project declares its own version for a module of the BOM
- **THEN** the `check` of that project fails.
