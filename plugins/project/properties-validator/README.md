# properties-validator

Validates properties files.

- **Plugin ID:** `dev.gradle.toolkit.properties-validator` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Custom utility plugin
- **Builds on:** properties-utils, validation-utils
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.properties-validator'
}

propertiesValidator {
    sources.from('config/app.properties')
    requiredKeys = ['app.name', 'server.port']
    valuePatterns = ['server.port': '[0-9]+']
}
```

## Configuration

In the `propertiesValidator` block:

| Property        | Type                    | Default | Meaning                                                                   |
|-----------------|-------------------------|---------|---------------------------------------------------------------------------|
| `sources`       | File collection         | empty   | Files to check; each must meet every rule                                 |
| `requiredKeys`  | List of String          | empty   | Keys that must have a value                                               |
| `valuePatterns` | Map of String to String | empty   | Regular expressions for whole values, by key; absent keys are not checked |

## Tasks

| Task                 | What it does                                                                                    |
|----------------------|-------------------------------------------------------------------------------------------------|
| `validateProperties` | Checks all files and reports every violation together; part of `check` when the project has one |

## Limits and prerequisites

- Rules without any file to check are an error.
- Errors name the key and pattern but never the value, which may be secret.
