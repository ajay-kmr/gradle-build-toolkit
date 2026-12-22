# documentation-check

Checks that documents exist and their local links work.

- **Plugin ID:** `dev.gradle.toolkit.documentation-check` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Custom utility plugin
- **Builds on:** Own Markdown link check
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.documentation-check'
}

documentationCheck {
    requiredDocuments = ['README.md', 'CHANGELOG.md']
}
```

## Configuration

In the `documentationCheck` block:

| Property            | Type            | Default                   | Meaning                                |
|---------------------|-----------------|---------------------------|----------------------------------------|
| `requiredDocuments` | List of String  | `README.md`               | Paths of documents that must exist     |
| `documents`         | File collection | `*.md` and `docs/**/*.md` | Markdown files whose links are checked |

## Tasks

| Task                 | What it does                                                                             |
|----------------------|------------------------------------------------------------------------------------------|
| `checkDocumentation` | Reports every missing document and broken link; part of `check` when the project has one |

## Limits and prerequisites

- Only links to local files are checked. Web links, links starting with `/` and heading anchors are not.
- `requiredDocuments.add(...)` replaces the default, as with any Gradle convention. List `README.md` too if you need it.
