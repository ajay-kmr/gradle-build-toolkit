# container-security

Scans a container image with Trivy.

- **Plugin ID:** `dev.gradle.toolkit.container-security` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** Trivy
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.docker-conventions'
    id 'dev.gradle.toolkit.container-security'
}

containerSecurity {
    image = "${dockerConventions.imageName.get()}:${version}"
}
tasks.named('scanContainer') { dependsOn 'dockerBuild' }
```

## Configuration

In the `containerSecurity` block:

| Property         | Type    | Default                                       | Meaning                                                                      |
|------------------|---------|-----------------------------------------------|------------------------------------------------------------------------------|
| `image`          | String  | required                                      | Image to scan, with its tag                                                  |
| `failOnSeverity` | String  | `HIGH`                                        | Lowest severity that fails: `UNKNOWN`, `LOW`, `MEDIUM`, `HIGH` or `CRITICAL` |
| `ignoreUnfixed`  | Boolean | `false`                                       | Whether to ignore vulnerabilities without a fix                              |
| `executable`     | String  | `trivy`                                       | Name or path of the executable                                               |
| `timeoutSeconds` | Long    | `900`                                         | How long the scan may take                                                   |
| `reportFile`     | File    | `build/reports/container-security/trivy.json` | Where the report is written                                                  |

## Tasks

| Task            | What it does                         |
|-----------------|--------------------------------------|
| `scanContainer` | Scans the image; not part of `check` |

## Limits and prerequisites

- Trivy must be installed. It downloads its vulnerability database, and the image if it is not local.
- The report lists only findings at or above `failOnSeverity`.
- **Not verified:** a run with the real Trivy. The tests use a stand-in executable.
