# dependency-security

Scans dependencies for known vulnerabilities with OWASP Dependency-Check.

- **Plugin ID:** `dev.gradle.toolkit.dependency-security` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** OWASP Dependency-Check
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java'
    id 'dev.gradle.toolkit.dependency-security'
}

dependencySecurity {
    failOnCvss = 8.0f
}
```

## Configuration

In the `dependencySecurity` block:

| Property     | Type    | Default                                        | Meaning                                                                         |
|--------------|---------|------------------------------------------------|---------------------------------------------------------------------------------|
| `failOnCvss` | Float   | `7.0`                                          | CVSS score, from 0 to 10, at which the scan fails; a value above 10 never fails |
| `autoUpdate` | Boolean | `true`                                         | Whether to update the vulnerability database first                              |
| `nvdApiKey`  | String  | `nvdApiKey` property or `NVD_API_KEY` variable | Key for the National Vulnerability Database                                     |

## Tasks

| Task               | What it does                                                           |
|--------------------|------------------------------------------------------------------------|
| `scanDependencies` | Scans dependencies and writes HTML and JSON reports to `build/reports` |

## Limits and prerequisites

- **Configuration cache exception:** the upstream plugin cannot support it. Running the scan discards the cache entry;
  other builds are unaffected, and the scan is not part of `check` or `build`.
- **Not verified:** a complete scan. The tests cover configuration only, because the first run downloads a large
  database. Run one scan before relying on it.
- Without an API key, the database download is very slow. Never commit the key.
