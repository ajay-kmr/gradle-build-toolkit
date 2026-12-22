# build-provenance

Writes an unsigned provenance statement for built artifacts.

- **Plugin ID:** `dev.gradle.toolkit.build-provenance` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Custom utility plugin
- **Builds on:** git-utils, metadata-utils
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java'
    id 'dev.gradle.toolkit.build-provenance'
}

buildProvenance {
    builderId = 'https://ci.example.com/builders/release'
}
```

## Configuration

In the `buildProvenance` block:

| Property              | Type            | Default                                   | Meaning                                  |
|-----------------------|-----------------|-------------------------------------------|------------------------------------------|
| `artifacts`           | File collection | output of every archive task              | Files to describe                        |
| `builderId`           | String          | based on the detected CI system           | URI that identifies what ran the build   |
| `repositoryDirectory` | Directory       | project directory                         | A directory inside the source repository |
| `outputFile`          | File            | `build/provenance/provenance.intoto.json` | Where the statement is written           |

## Tasks

| Task                 | What it does                                  |
|----------------------|-----------------------------------------------|
| `generateProvenance` | Builds the artifacts and writes the statement |

## Limits and prerequisites

- **The statement is unsigned and says so.** On its own it proves nothing about who built the artifacts and reaches no
  SLSA level. Have your CI system attest it for that.
- Outside a Git repository, the source is left out. Credentials in the remote URL are removed.
