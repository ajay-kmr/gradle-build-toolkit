# file-operations

Makes the file task types available by their simple names.

- **Plugin ID:** `dev.gradle.toolkit.file-operations` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Custom utility plugin
- **Builds on:** Gradle file APIs
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.file-operations'
}

tasks.register('processConfig', ReplaceTokens) {
    sources.from('src/config')
    tokens = [version: '1.0']
    outputDirectory = layout.buildDirectory.dir('config')
}
```

## Tasks

| Task                   | What it does                                                                                        |
|------------------------|-----------------------------------------------------------------------------------------------------|
| `CopyInto (type)`      | Copies `sources` into `outputDirectory`, applying `renames`                                         |
| `ReplaceTokens (type)` | Copies UTF-8 files and replaces `tokens` between `beginToken` and `endToken`, both `@` by default   |
| `ChecksumFiles (type)` | Writes digests of `sources` to `fileName` in `outputDirectory`; `algorithm` is `SHA-256` by default |

## Limits and prerequisites

- The plugin registers no tasks. Register the types above yourself.
- `renames` maps a file's relative path to a new one. A destination outside `outputDirectory` fails before anything is
  written.
- A token without a value is an error.
- Files whose source was removed stay in `outputDirectory`, as with Gradle's `Copy`.
