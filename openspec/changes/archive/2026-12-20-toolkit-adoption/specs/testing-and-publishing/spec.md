# Spec Delta

## ADDED Requirements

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
