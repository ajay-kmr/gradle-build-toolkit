# license-compliance

Reports dependency licenses and checks them against an allow list.

- **Plugin ID:** `dev.gradle.toolkit.license-compliance` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** Gradle License Report
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java'
    id 'dev.gradle.toolkit.license-compliance'
}

licenseCompliance {
    allowedLicenses = ['Apache License, Version 2.0', 'MIT License']
}
```

## Configuration

In the `licenseCompliance` block:

| Property          | Type           | Default | Meaning                                                                                    |
|-------------------|----------------|---------|--------------------------------------------------------------------------------------------|
| `allowedLicenses` | List of String | empty   | Names of allowed licenses, as regular expressions; without any, licenses are only reported |

## Tasks

| Task            | What it does                                                                                      |
|-----------------|---------------------------------------------------------------------------------------------------|
| `checkLicenses` | Writes `build/reports/dependency-license/licenses.json` and rejects licenses that are not allowed |

## Limits and prerequisites

- **Configuration cache exception:** the upstream plugin cannot support it. Running the check discards the cache entry;
  other builds are unaffected, and the check is not part of `check` or `build`.
- Rejected dependencies are listed in `build/reports/dependency-license/dependencies-without-allowed-license.json`.
- Licenses come from dependency metadata, which can be missing or wrong. This is not legal advice.
