# git-changelog

Generates a Markdown changelog from commits.

- **Plugin ID:** `dev.gradle.toolkit.git-changelog` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Custom utility plugin
- **Builds on:** git-utils
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.git-changelog'
}

gitChangelog {
    from = 'v1.0.0'
}
```

## Configuration

In the `gitChangelog` block:

| Property              | Type      | Default                                    | Meaning                           |
|-----------------------|-----------|--------------------------------------------|-----------------------------------|
| `from`                | String    | nearest release tag, else the first commit | Revision to start after           |
| `to`                  | String    | `HEAD`                                     | Last revision to include          |
| `tagPrefix`           | String    | `v`                                        | Prefix of release tags            |
| `title`               | String    | `Changelog`                                | Heading                           |
| `outputFile`          | File      | `build/changelog/CHANGELOG.md`             | Where the task writes             |
| `repositoryDirectory` | Directory | project directory                          | A directory inside the repository |

## Tasks

| Task                | What it does                              |
|---------------------|-------------------------------------------|
| `generateChangelog` | Writes the changelog for the commit range |

## Limits and prerequisites

- On a tagged commit, the default range is empty. Set `from` to the previous release tag to list what it contains.
- A shallow clone lists only the commits it has.
