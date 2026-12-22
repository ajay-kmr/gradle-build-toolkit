# git-metadata

Provides Git repository metadata as lazy values and as a file.

- **Plugin ID:** `dev.gradle.toolkit.git-metadata` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Custom utility plugin
- **Builds on:** Eclipse JGit
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.git-metadata'
}

def commit = gitMetadata.shortCommit
tasks.register('showCommit') {
    doLast { println commit.get() }
}
```

## Configuration

In the `gitMetadata` block:

| Property              | Type      | Default                    | Meaning                           |
|-----------------------|-----------|----------------------------|-----------------------------------|
| `repositoryDirectory` | Directory | project directory          | A directory inside the repository |
| `outputFile`          | File      | `build/git/git.properties` | Where the task writes             |

## Tasks

| Task          | What it does                                                   |
|---------------|----------------------------------------------------------------|
| `gitMetadata` | Writes branch, commit, tags, dirty, detached and shallow state |

## Limits and prerequisites

- `branch`, `commit`, `shortCommit` and `dirty` are read-only providers on the extension. `branch` is absent for a
  detached HEAD.
- Reading a provider while the build is configured makes the configuration cache depend on the repository state.
- The project must be in a Git repository when a value is read. The Git executable is not needed.
