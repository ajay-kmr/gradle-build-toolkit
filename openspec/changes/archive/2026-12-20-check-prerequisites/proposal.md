# Proposal

## Why

Four more plugins succeed without doing anything when a prerequisite is missing, which the requirement "No silent
passes"
forbids. With `artifact-signing`, unsigned files could be released by mistake.

## What Changes

- **BREAKING** `artifact-signing`: enabling it without a publishing plugin is an error.
- **BREAKING** `properties-validator`: rules without any file to check are an error.
- **BREAKING** `git-validation`: running `validateGit` without any rule is an error.
- **BREAKING** `license-header`: its tasks fail without a Java plugin, and so does `check` if a header is set.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `security-plugins`, `project-plugins`, `git-plugins`, `quality-plugins`: missing prerequisites are errors.

## Impact

Builds that passed without being checked can now fail. Nothing is released yet.
