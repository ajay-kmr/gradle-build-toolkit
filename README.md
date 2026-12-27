# gradle-build-toolkit

Organization-wide collection of reusable Gradle plugins, adapters and build utilities.

## Goals

- Standardize builds across repositories.
- Reuse mature open-source plugins and libraries.
- Provide stable organization-specific APIs and defaults.
- Avoid duplicated build logic.
- Support maintainable CI/CD, security, testing and publishing workflows.

## Repository inventory

- **59 plugin modules** across 13 categories.
- **12 shared library modules**.
- Composite convention plugins for common project types.
- [multi-repo-plugin](multi-repo-plugin/README.md): builds, tests and runs many Gradle repositories in dependency order.
  It replaces the deprecated script [gradle-workspace](tools/gradle-workspace/README.md).

## Build

Requires JDK 21. `toolkitJavaVersion` in `gradle.properties` sets the Java version for all modules; see
[compatibility](docs/java-and-gradle-compatibility.md).

```bash
./gradlew build
./gradlew printModuleInventory
```

## Status

Every plugin is implemented and tested with Gradle 9.9.4, but none is released. Plugin IDs start with
`dev.gradle.toolkit`. Start with [getting started](docs/getting-started.md) and the
[examples](examples).

See [architecture](docs/architecture.md), [plugin catalog](docs/plugin-catalog.md),
and [implementation strategy](docs/plugin-implementation-strategy.md).
