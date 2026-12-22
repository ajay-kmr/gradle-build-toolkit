# Spec Delta

## MODIFIED Requirements

### Requirement: Git validation

The `git-validation` plugin SHALL provide a `validateGit` task checking configured rules for branch name, commit message
and clean working tree. Running it without any rule SHALL be an error.

#### Scenario: Branch name violates the rule

- **WHEN** the branch does not match the configured pattern
- **THEN** the task fails naming the branch, the pattern and the property to change.

#### Scenario: No rules

- **WHEN** `validateGit` runs and no rule is configured
- **THEN** the task fails listing the available rules.
