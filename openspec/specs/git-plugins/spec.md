# git-plugins Specification

## Purpose

Define what the five Git plugins expose to consumer builds: repository metadata, derived versions, changelogs, policy
checks and hook installation.

## Requirements

### Requirement: Git metadata

The `git-metadata` plugin SHALL provide branch, commit, tags and dirty state as lazy values, and a `gitMetadata` task
that writes them to a properties file.

#### Scenario: Detached HEAD in CI

- **WHEN** `gitMetadata` runs on a detached HEAD
- **THEN** the commit is written and the branch is reported as absent rather than guessed.

### Requirement: Git-derived version

The `git-versioning` plugin SHALL derive a semantic version from the nearest version tag, distance and dirty state, and
expose it as a provider. It SHALL NOT change `project.version` unless the consumer opts in.

#### Scenario: Commits after a tag

- **WHEN** HEAD is three commits after tag `v1.2.0`
- **THEN** the derived version is a pre-release of `1.2.1` that includes the distance and short commit.

### Requirement: Git changelog

The `git-changelog` plugin SHALL generate a Markdown changelog for a configurable commit range, grouped by Conventional
Commit type.

#### Scenario: Unconventional message

- **WHEN** a commit does not follow Conventional Commits
- **THEN** it is listed under an 'Other' group and not dropped.

### Requirement: Git validation

The `git-validation` plugin SHALL provide a `validateGit` task checking configured rules for branch name, commit message
and clean working tree. Running it without any rule SHALL be an error.

#### Scenario: Branch name violates the rule

- **WHEN** the branch does not match the configured pattern
- **THEN** the task fails naming the branch, the pattern and the property to change.

#### Scenario: No rules

- **WHEN** `validateGit` runs and no rule is configured
- **THEN** the task fails listing the available rules.

### Requirement: Git hooks

The `git-hooks` plugin SHALL install configured hooks only through an explicit `installGitHooks` task, and MUST NOT
overwrite a hook it did not create unless told to.

#### Scenario: Existing custom hook

- **WHEN** a hook not written by the toolkit already exists
- **THEN** the task fails, naming the file, and leaves it unchanged.
