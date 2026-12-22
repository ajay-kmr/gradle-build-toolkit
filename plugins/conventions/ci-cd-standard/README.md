# ci-cd-standard

The standard metadata for builds in delivery pipelines.

- **Plugin ID:** `dev.gradle.toolkit.ci-cd-standard` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Composite convention plugin
- **Builds on:** git-metadata, ci-detection, build-metadata
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java'
    id 'dev.gradle.toolkit.ci-cd-standard'
}
```

## Tasks

| Task         | What it does                            |
|--------------|-----------------------------------------|
| `ciMetadata` | Writes Git, build and artifact metadata |

## Limits and prerequisites

- It applies the toolkit plugins listed above. Configure each with its own extension, described in its README.
- `ciMetadata` needs a Git repository, because `git-metadata` does.
