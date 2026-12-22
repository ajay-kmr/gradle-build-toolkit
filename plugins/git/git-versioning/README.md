# git-versioning

Derives a semantic version from Git tags.

- **Plugin ID:** `dev.gradle.toolkit.git-versioning` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Custom utility plugin
- **Builds on:** git-utils, version-utils
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.git-versioning'
}

gitVersioning {
    applyToProject = true
}
```

## Configuration

In the `gitVersioning` block:

| Property              | Type      | Default           | Meaning                                               |
|-----------------------|-----------|-------------------|-------------------------------------------------------|
| `tagPrefix`           | String    | `v`               | Text before the version in a version tag              |
| `initialVersion`      | String    | `0.1.0`           | Version to count towards before the first version tag |
| `applyToProject`      | Boolean   | `false`           | Whether to set `project.version`                      |
| `repositoryDirectory` | Directory | project directory | A directory inside the repository                     |

## Tasks

| Task              | What it does                                         |
|-------------------|------------------------------------------------------|
| `printGitVersion` | Prints the derived version; use `--quiet` in scripts |

## Limits and prerequisites

- A clean tagged commit gives the tag's version. Otherwise the result looks like `1.2.1-dev.3+1a2b3c4d`, with `.dirty`
  appended for uncommitted changes.
- With `applyToProject`, each new commit invalidates the configuration cache, because the version is read while
  configuring.
- A shallow clone without a reachable version tag is an error, not a guess. Fetch full history in CI.
- `+` is not allowed in container image tags. Replace it before using the version there.
