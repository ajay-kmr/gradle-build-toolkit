# archive-operations

Makes the archive task types available by their simple names.

- **Plugin ID:** `dev.gradle.toolkit.archive-operations` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Custom utility plugin
- **Builds on:** JDK / Commons Compress
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.archive-operations'
}

tasks.register('packDocs', CreateArchive) {
    sourceDirectory = file('docs')
    archiveFile = layout.buildDirectory.file('docs.zip')
}
```

## Tasks

| Task                    | What it does                                                                                       |
|-------------------------|----------------------------------------------------------------------------------------------------|
| `CreateArchive (type)`  | Archives `sourceDirectory` into `archiveFile` with sorted entries and fixed times                  |
| `ExtractArchive (type)` | Extracts `archiveFile` into `outputDirectory`, up to `maxEntries` (100,000) and `maxBytes` (4 GiB) |

## Limits and prerequisites

- The plugin registers no tasks. Register the types above yourself.
- The file name selects the format: `.zip`, `.jar`, `.tar.gz` or `.tgz`.
- Archives with links, special files or entries outside the destination are rejected before anything is written.
- Extraction does not restore file permissions. Empty directories are not archived.
