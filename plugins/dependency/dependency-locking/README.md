# dependency-locking

Activates Gradle dependency locking.

- **Plugin ID:** `dev.gradle.toolkit.dependency-locking` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** Gradle dependency locking
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java'
    id 'dev.gradle.toolkit.dependency-locking'
}

lockedDependencies {
    lockMode = 'strict'
}
```

## Configuration

In the `lockedDependencies` block:

| Property         | Type           | Default                                      | Meaning                                                                                          |
|------------------|----------------|----------------------------------------------|--------------------------------------------------------------------------------------------------|
| `lockMode`       | String         | `default`                                    | `strict` also fails when a configuration has no lock state; `lenient` ignores additional modules |
| `configurations` | List of String | main and test compile and runtime classpaths | Configurations to lock                                                                           |

## Limits and prerequisites

- The extension is named `lockedDependencies`, because Gradle already uses `dependencyLocking`.
- Run `./gradlew dependencies --write-locks` to create or update `gradle.lockfile`, then commit it. Each subproject has
  its own lock file: run `./gradlew :<subproject>:dependencies --write-locks`.
- In `default` and `lenient` mode, nothing is checked until the lock file exists. The build warns about that, except
  when
  it reuses the configuration cache. Use `strict` to fail instead.
- A name in `configurations` that the project does not have is an error.
