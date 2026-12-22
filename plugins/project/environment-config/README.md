# environment-config

Merges base and environment-specific configuration.

- **Plugin ID:** `dev.gradle.toolkit.environment-config` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Custom utility plugin
- **Builds on:** properties-utils, yaml-utils, environment-utils
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.environment-config'
}

// ./gradlew generateEnvironmentConfig -Penvironment=prod
environmentConfig {
    configDirectory = file('src/config')
}
```

## Configuration

In the `environmentConfig` block:

| Property            | Type      | Default             | Meaning                                                                    |
|---------------------|-----------|---------------------|----------------------------------------------------------------------------|
| `environment`       | String    | `-Penvironment`     | Selected environment                                                       |
| `configDirectory`   | Directory | `config`            | Where the configuration files are                                          |
| `baseName`          | String    | `application`       | Base file name without extension                                           |
| `allowBooleanWords` | Boolean   | `false`             | Whether an unquoted `yes`, `no`, `on` or `off` is accepted as a YAML value |
| `outputDirectory`   | Directory | `build/environment` | Where the merged file is written                                           |

## Tasks

| Task                        | What it does                                                    |
|-----------------------------|-----------------------------------------------------------------|
| `generateEnvironmentConfig` | Merges `<baseName>.<ext>` with `<baseName>-<environment>.<ext>` |

## Limits and prerequisites

- YAML follows version 1.2: only `true` and `false` are booleans. An unquoted `yes`, `no`, `on` or `off` as a value is
  an
  error, because other tools read it as a boolean. Write `true` or `false`, or quote it if you mean text.
- `allowBooleanWords = true` accepts these words as text and writes them in quotes. Helm takes the text `"no"` for true.
- The base file decides the format: `.properties`, `.yaml` or `.yml`, checked in that order. The environment file must
  use the same extension.
- YAML mappings merge recursively; sequences are replaced. Comments are lost.
- To package the result, add `tasks.named('generateEnvironmentConfig')` to `sourceSets.main.resources`.
