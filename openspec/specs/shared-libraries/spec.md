# Shared Libraries Specification

## Purpose

Define the toolkit-owned shared libraries used by plugin modules.

## Requirements

### Requirement: Shared library catalog

The repository SHALL include the initial 11 shared library module scaffolds.

#### Scenario: List library modules

- **WHEN** `printModuleInventory` runs
- **THEN** its output includes the 11 libraries in the initial shared library catalog.

### Requirement: Adapter boundaries

Shared libraries SHALL provide stable toolkit-owned APIs and hide third-party implementation types where practical.
Exposing a third-party type requires an explicit, recorded compatibility decision.

#### Scenario: Replace an underlying library

- **WHEN** the third-party library behind an adapter is replaced
- **THEN** plugins using the toolkit-owned API compile without source changes.

### Requirement: Reuse mature dependencies

Shared libraries SHALL reuse mature Java libraries for established capabilities unless a recorded rationale justifies a
custom implementation.

#### Scenario: Implement an established capability

- **WHEN** a library needs an established capability such as JSON parsing
- **THEN** it wraps a maintained upstream library rather than reimplementing the engine.

### Requirement: Reusable logic placement

Genuinely reusable logic SHALL live in shared library modules. Abstractions SHALL be introduced for demonstrated reuse,
not speculatively.

#### Scenario: Logic used by one plugin

- **WHEN** logic has a single consumer and no demonstrated reuse need
- **THEN** it stays in that plugin as a direct implementation.

### Requirement: Small public API with internal implementation

Library public APIs SHALL be small and cohesive. Implementation classes SHALL live in internal packages and carry no
compatibility promise.

#### Scenario: Change an internal class

- **WHEN** a class in an `internal` package changes incompatibly
- **THEN** it is not treated as a breaking public change.

### Requirement: Gradle-independent library APIs

General-purpose libraries MUST NOT expose `Project`, `ProjectInternal` or Gradle internal types, and SHALL prefer
standard Java types such as `java.nio.file.Path`.

#### Scenario: Use a library outside a Gradle build

- **WHEN** a unit test calls a general-purpose library API
- **THEN** it does so with standard Java types and without constructing a Gradle `Project`.

### Requirement: Explicit result and error contracts

Library APIs SHALL define explicit result and error contracts instead of ambiguous null behavior.

#### Scenario: Requested value is absent

- **WHEN** an operation can legitimately find nothing
- **THEN** its API expresses absence explicitly, and reports failures as documented errors distinct from absence.

### Requirement: Git repository edge cases

The `git-utils` change specification SHALL define behavior for non-repository paths, detached HEAD, shallow clones,
missing tags and inaccessible repositories before `git-utils` is implemented.

#### Scenario: Review the git-utils change

- **WHEN** the `git-utils` change is reviewed
- **THEN** each listed edge case has a defined outcome and a corresponding test task.

### Requirement: Git repository outcomes

`git-utils` SHALL report a non-repository path and an inaccessible repository as distinct errors, a detached HEAD as an
absent branch, a missing tag as an empty result, and whether the clone is shallow.

#### Scenario: Open a non-repository path

- **WHEN** a directory outside any repository is opened
- **THEN** a 'not a repository' error naming the path is returned, distinct from an access error.

### Requirement: Worktree and subdirectory discovery

`git-utils` SHALL find the repository from any subdirectory and from a linked worktree.

#### Scenario: Nested module

- **WHEN** a repository is opened from a module subdirectory
- **THEN** the enclosing repository's metadata is returned.

### Requirement: Structured parse errors

`json-utils` and `yaml-utils` SHALL report parse failures with source, line and column.

#### Scenario: Malformed input

- **WHEN** a malformed document is parsed
- **THEN** the error states its source, line and column.

### Requirement: Safe extraction limits

`archive-utils` SHALL reject entries resolving outside the destination and archives exceeding configurable entry-count
or size limits.

#### Scenario: Oversized archive

- **WHEN** an archive expands beyond the limit
- **THEN** extraction stops with an error stating the limit.

### Requirement: Version ordering

`version-utils` SHALL order versions by Semantic Versioning precedence.

#### Scenario: Pre-release order

- **WHEN** `1.0.0-rc.1` is compared with `1.0.0`
- **THEN** the release candidate is lower.

### Requirement: YAML values

`yaml-utils` SHALL read values by YAML 1.2, where only `true` and `false` are booleans, and SHALL quote text on writing
that would otherwise be read as another type. A list at the top level SHALL be one document.

#### Scenario: Unquoted yes and no

- **WHEN** a document contains an unquoted `yes` or `no`
- **THEN** the value is text.

#### Scenario: Text that looks like a number

- **WHEN** the text `0x1F` is written and read again
- **THEN** it is still text.

### Requirement: Ambiguous YAML values

`yaml-utils` SHALL find unquoted values that YAML 1.1 reads as booleans and YAML 1.2 as text, with their positions.
Keys, quoted text and explicitly tagged text MUST NOT be reported.

#### Scenario: Key and value

- **WHEN** a document contains `on: no`
- **THEN** only `no` is reported.

## Initial shared library catalog

| Library             | Intended responsibility                                                  |
|---------------------|--------------------------------------------------------------------------|
| `git-utils`         | Git repository access and metadata abstraction; JGit adapter             |
| `properties-utils`  | Loading, resolving and extracting structured property sets               |
| `metadata-utils`    | Shared build, project, artifact and environment metadata models          |
| `file-utils`        | Filesystem operations with explicit paths and predictable behavior       |
| `json-utils`        | JSON parsing, serialization and transformation                           |
| `yaml-utils`        | YAML parsing, serialization and transformation                           |
| `process-utils`     | Controlled external process execution; never during plugin configuration |
| `archive-utils`     | Archive creation, extraction and inspection                              |
| `version-utils`     | Version parsing, comparison and derivation                               |
| `environment-utils` | Environment and CI environment detection                                 |
| `validation-utils`  | Reusable validation rules, result models and diagnostics                 |

## Git adapter API direction

`git-utils` SHOULD expose toolkit-owned abstractions along these lines:

- `GitProvider.openRepository(Path)`
- `GitRepository.getMetadata()`
- `GitRepository.getCurrentBranch()`
- `GitRepository.getLatestCommit()`
- `GitRepository.getCommits(int)`
- `GitRepository.getTags()`
- `GitRepository.hasUncommittedChanges()`

The JGit implementation SHOULD be internal (for example, `internal.jgit`). JGit is the selected default implementation
dependency. Grgit is not the foundation for this adapter. Native Git CLI may be used where the executable is better
suited, such as hook installation, but its execution must be isolated and explicit.

## Status

All 11 libraries are implemented and unit tested.
