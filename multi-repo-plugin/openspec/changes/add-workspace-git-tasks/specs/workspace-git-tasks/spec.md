## ADDED Requirements

### Requirement: Git tasks
The plugin SHALL provide `pullAll`, `pushAll`, `switchAll`, `checkoutAll`, `branchAll`, `addAll` and `commitAll`, which run the Git command of that name in each selected repository and continue after a failure.

#### Scenario: Branch of the remote
- GIVEN `--branch=main`
- WHEN `pullAll` or `pushAll` runs
- THEN it SHALL pull or push that branch of `origin`

#### Scenario: Missing branch
- GIVEN no `--branch`
- WHEN `switchAll`, `checkoutAll` or `branchAll` runs
- THEN it SHALL fail before any repository is changed

### Requirement: Commit only staged changes
`commitAll` SHALL skip a repository that has nothing staged.

#### Scenario: Changes in one repository
- GIVEN two repositories, one of them with staged changes
- WHEN `commitAll` runs
- THEN it SHALL commit in that one, show the other as skipped, and succeed
