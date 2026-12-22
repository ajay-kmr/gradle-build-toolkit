# sbom-generation

Generates a CycloneDX bill of materials.

- **Plugin ID:** `dev.gradle.toolkit.sbom-generation` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** CycloneDX Gradle Plugin
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java'
    id 'dev.gradle.toolkit.sbom-generation'
}
```

## Configuration

In the `sbomGeneration` block:

| Property         | Type           | Default                       | Meaning                   |
|------------------|----------------|-------------------------------|---------------------------|
| `configurations` | List of String | `runtimeClasspath`            | Configurations to include |
| `outputFile`     | File           | `build/reports/sbom/bom.json` | Where the SBOM is written |

## Tasks

| Task           | What it does                                       |
|----------------|----------------------------------------------------|
| `generateSbom` | Generates the CycloneDX JSON file for this project |

## Limits and prerequisites

- Each project gets its own SBOM. For one that covers all modules, use the upstream task `cyclonedxBom`.
- The SBOM lists what Gradle resolves. It does not cover base images or files added by hand.
