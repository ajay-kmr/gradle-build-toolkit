# code-quality

Runs Checkstyle and PMD with bundled rules that consumers can replace.

- **Plugin ID:** `dev.gradle.toolkit.code-quality` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** Checkstyle, PMD
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java'
    id 'dev.gradle.toolkit.code-quality'
}

codeQuality {
    checkstyleConfig = file('config/checkstyle.xml')
}
```

## Configuration

In the `codeQuality` block:

| Property            | Type    | Default       | Meaning                                                     |
|---------------------|---------|---------------|-------------------------------------------------------------|
| `checkstyleConfig`  | File    | bundled rules | Checkstyle configuration to use instead                     |
| `pmdRuleSet`        | File    | bundled rules | PMD rule set to use instead                                 |
| `checkstyleVersion` | String  | `14.5.0`      | Checkstyle version                                          |
| `pmdVersion`        | String  | `7.30.0`      | PMD version                                                 |
| `failOnViolation`   | Boolean | `true`        | Whether violations fail the build; they are always reported |

## Tasks

| Task                             | What it does                    |
|----------------------------------|---------------------------------|
| `checkstyleMain, checkstyleTest` | Run Checkstyle; part of `check` |
| `pmdMain, pmdTest`               | Run PMD; part of `check`        |

## Limits and prerequisites

- It takes effect when a Java plugin is applied. Without one, the build shows a warning. A repository with Checkstyle
  and PMD is needed.
- The bundled rules look for likely mistakes and inconsistent names, not formatting.
