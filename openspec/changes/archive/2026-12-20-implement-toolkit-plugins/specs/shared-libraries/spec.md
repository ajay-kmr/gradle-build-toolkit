# Spec Delta

## ADDED Requirements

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
