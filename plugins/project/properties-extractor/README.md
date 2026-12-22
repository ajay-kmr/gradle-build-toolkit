# properties-extractor

Extracts selected properties from files.

- **Plugin ID:** `dev.gradle.toolkit.properties-extractor` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Custom utility plugin
- **Builds on:** properties-utils, Jackson
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.properties-extractor'
}

propertiesExtractor {
    sources.from('src/main/resources/application.properties')
    includes = ['app.*']
}
```

## Configuration

In the `propertiesExtractor` block:

| Property        | Type                   | Default                                         | Meaning                                   |
|-----------------|------------------------|-------------------------------------------------|-------------------------------------------|
| `sources`       | File collection        | empty                                           | Properties files to read; later files win |
| `includes`      | List of String         | all keys                                        | Patterns of keys to include               |
| `excludes`      | List of String         | empty                                           | Patterns of keys to exclude               |
| `sensitiveKeys` | List of String         | `*password*`, `*secret*`, `*token*` and similar | Patterns of keys whose values are masked  |
| `format`        | `PROPERTIES` or `JSON` | `PROPERTIES`                                    | Output format                             |
| `outputFile`    | File                   | `build/extracted/extracted.<format>`            | Where the task writes                     |

## Tasks

| Task                | What it does                   |
|---------------------|--------------------------------|
| `extractProperties` | Writes the selected properties |

## Limits and prerequisites

- Patterns ignore case, and `*` matches any characters.
- Masking goes by key name only. A secret under a harmless name is not recognized.
