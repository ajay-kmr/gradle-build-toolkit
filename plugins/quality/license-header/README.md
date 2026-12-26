# license-header

Checks license headers of Java sources with Spotless.

- **Plugin ID:** `dev.gradle.toolkit.license-header` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** Spotless
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java'
    id 'dev.gradle.toolkit.license-header'
}

licenseHeader {
    header = '/* Copyright $YEAR Example Ltd. */'
}
```

## Configuration

In the `licenseHeader` block:

| Property | Type   | Default  | Meaning                                                               |
|----------|--------|----------|-----------------------------------------------------------------------|
| `header` | String | required | The whole header comment; `$YEAR` stands for a year or range of years |

## Tasks

| Task                 | What it does                                             |
|----------------------|----------------------------------------------------------|
| `checkLicenseHeader` | Fails if a Java source lacks the header; part of `check` |
| `applyLicenseHeader` | Adds or updates the header in Java sources               |

## Limits and prerequisites

- It covers Java sources only. Without a Java plugin, its tasks fail, and `check` fails too if a header is set. Apply it
  only to the projects that have Java sources.
- Generated sources in `build/generated` are left out.
- It applies Spotless, so further Spotless formats can be configured in the `spotless` block.
