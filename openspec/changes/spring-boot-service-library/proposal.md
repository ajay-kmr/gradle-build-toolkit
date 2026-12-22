# Proposal

## Why

Repositories that build libraries of one Spring Boot service apply the same two plugins and then the same script of
settings: toolchain, compiler options, test JVM, version pins and analysis rules. The script and its rule files are
copied into every repository, 28 times in the first consumer.

## What Changes

- New composite convention `spring-boot-service-library`: `spring-boot-library`, `static-analysis` and those settings.
- New composite convention `spring-boot-service-application`: the same on `spring-boot-application`.
- Each setting comes from the repository's Gradle properties if set, and else from the plugin.
- Each rule file comes from the repository's `config/quality` if it exists, and else from a bundled file.
- The catalog has 58 plugin modules.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `convention-plugins`: adds the service library and service application conventions.
- `plugin-catalog`: 58 modules.

## Impact

No existing plugin changes. Consumers adopt the convention one repository at a time.
