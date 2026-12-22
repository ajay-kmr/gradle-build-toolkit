# secret-detection

Scans for secrets with Gitleaks.

- **Plugin ID:** `dev.gradle.toolkit.secret-detection` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** Gitleaks
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.secret-detection'
}

secretDetection {
    scanHistory = true
}
```

## Configuration

In the `secretDetection` block:

| Property          | Type      | Default                                        | Meaning                                                      |
|-------------------|-----------|------------------------------------------------|--------------------------------------------------------------|
| `executable`      | String    | `gitleaks`                                     | Name or path of the executable                               |
| `sourceDirectory` | Directory | project directory                              | Directory to scan                                            |
| `scanHistory`     | Boolean   | `false`                                        | Whether to scan the Git history instead of the current files |
| `configFile`      | File      | Gitleaks default                               | Gitleaks configuration                                       |
| `timeoutSeconds`  | Long      | `600`                                          | How long the scan may take                                   |
| `reportFile`      | File      | `build/reports/secret-detection/gitleaks.json` | Redacted report                                              |

## Tasks

| Task            | What it does                                                     |
|-----------------|------------------------------------------------------------------|
| `detectSecrets` | Runs the scan and fails if it finds secrets; not part of `check` |

## Limits and prerequisites

- Gitleaks 8.19 or later must be installed.
- **Not verified:** a run with the real Gitleaks. The tests use a stand-in executable.
- A secret that was found must be revoked, not only removed.
