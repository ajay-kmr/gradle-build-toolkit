# git-validation

Checks the Git repository against configured rules.

- **Plugin ID:** `dev.gradle.toolkit.git-validation` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Custom utility plugin
- **Builds on:** git-utils, validation-utils
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.git-validation'
}

gitValidation {
    branchPattern = 'main|(feature|fix)/[a-z0-9-]+'
    commitMessagePattern = '(feat|fix|docs|chore)(\\(.+\\))?!?: .+'
}
```

## Configuration

In the `gitValidation` block:

| Property                  | Type      | Default            | Meaning                                                            |
|---------------------------|-----------|--------------------|--------------------------------------------------------------------|
| `branchPattern`           | String    | none               | Regular expression for the whole branch name                       |
| `commitMessagePattern`    | String    | none               | Regular expression for the first line of the latest commit message |
| `requireCleanWorkingTree` | Boolean   | `false`            | Whether uncommitted changes are an error                           |
| `branch`                  | String    | checked-out branch | Branch name to check, for CI systems that detach HEAD              |
| `repositoryDirectory`     | Directory | project directory  | A directory inside the repository                                  |

## Tasks

| Task          | What it does                                                     |
|---------------|------------------------------------------------------------------|
| `validateGit` | Checks every configured rule and reports all violations together |

## Limits and prerequisites

- A rule without a pattern is not checked, but running `validateGit` without any rule is an error. The task is not part
  of `check`; add it there if you want that.
