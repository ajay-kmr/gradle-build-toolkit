# release-automation

Checks that a release can be made and tags it on request.

- **Plugin ID:** `dev.gradle.toolkit.release-automation` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Custom utility plugin
- **Builds on:** git-utils, version-utils
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.release-automation'
}

version = '1.2.0'

releaseAutomation {
    releaseBranchPattern = 'main'
    allowTagging = providers.gradleProperty('release').present
}
```

## Configuration

In the `releaseAutomation` block:

| Property               | Type      | Default           | Meaning                                              |
|------------------------|-----------|-------------------|------------------------------------------------------|
| `version`              | String    | project version   | Version to release                                   |
| `tagPrefix`            | String    | `v`               | Text before the version in the tag                   |
| `releaseBranchPattern` | String    | none              | Regular expression that the branch must match        |
| `allowTagging`         | Boolean   | `false`           | Whether `createReleaseTag` may change the repository |
| `repositoryDirectory`  | Directory | project directory | A directory inside the repository                    |

## Tasks

| Task               | What it does                                                                  |
|--------------------|-------------------------------------------------------------------------------|
| `releaseCheck`     | Checks version, working tree, branch and that the tag is new; changes nothing |
| `createReleaseTag` | Repeats the checks and creates an annotated tag                               |

## Limits and prerequisites

- Nothing is pushed or published. Push the tag yourself; publish with `maven-publishing`.
- Tagging needs `user.name` and `user.email` in the Git configuration. Tags are not signed.
