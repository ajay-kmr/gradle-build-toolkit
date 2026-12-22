# artifact-signing

Signs publications when the consumer opts in.

- **Plugin ID:** `dev.gradle.toolkit.artifact-signing` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** Gradle Signing Plugin
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java-library'
    id 'maven-publish'
    id 'dev.gradle.toolkit.artifact-signing'
}

artifactSigning {
    enabled = providers.environmentVariable('CI').present
}
```

## Configuration

In the `artifactSigning` block:

| Property        | Type    | Default                    | Meaning                                                         |
|-----------------|---------|----------------------------|-----------------------------------------------------------------|
| `enabled`       | Boolean | `false`                    | Whether to sign publications                                    |
| `key`           | String  | `signingKey` property      | ASCII-armored private key                                       |
| `password`      | String  | `signingPassword` property | Password of the key                                             |
| `useGpgCommand` | Boolean | `false`                    | Whether to sign with the `gpg` command and its key ring instead |

## Limits and prerequisites

- It signs every publication of the `maven-publish` plugin. Enabling signing without that plugin is an error.
- In CI, pass the key as `ORG_GRADLE_PROJECT_signingKey` and the password as `ORG_GRADLE_PROJECT_signingPassword`. Never
  commit them.
- The configuration cache stores Gradle properties encrypted in `.gradle`; do not share that directory.
