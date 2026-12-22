# Plugin Catalog Specification

## Purpose

Define the initial set of plugin modules and their naming/consumption model.

## Requirements

### Requirement: Broad catalog scaffold

The repository SHALL contain the 56 plugin module directories/build definitions across 13 categories. Modules
may be scaffolded before their production functionality is implemented.

#### Scenario: List catalog modules

- **WHEN** `printModuleInventory` runs
- **THEN** its output includes the 56 plugin modules in the initial module catalog.

### Requirement: Stable plugin IDs

Each plugin module SHALL declare a stable plugin ID following:

`dev.gradle.toolkit.<module-name>`

#### Scenario: Declare a plugin ID

- **WHEN** a plugin module is added
- **THEN** its ID is the namespace followed by its module name
- **AND** no other toolkit module declares the same ID.

### Requirement: Independent plugin consumption

Each focused plugin SHALL be applicable on its own, and each plugin module SHOULD be independently publishable where
appropriate.

#### Scenario: Apply one focused plugin

- **WHEN** a consumer applies a single focused plugin without any composite convention
- **THEN** the plugin works with its documented prerequisites only
- **AND** unrelated toolkit plugins are not applied.

### Requirement: Composite conventions

Composite convention plugins SHALL compose lower-level toolkit plugins and/or upstream plugins rather than duplicate
their behavior.

#### Scenario: Apply a composite convention

- **WHEN** a consumer applies a composite convention such as `java-library`
- **THEN** the convention applies its documented set of lower-level plugins and defaults
- **AND** the consumer can override those defaults through documented extension points.

### Requirement: Plugin namespace

Artifacts and plugin IDs SHALL use the namespace `dev.gradle.toolkit`, defined once by `toolkitGroup`. Published plugin
IDs SHALL be treated as compatibility-sensitive public identifiers.

#### Scenario: Inspect a published plugin

- **WHEN** a toolkit plugin is published
- **THEN** its marker artifact has the group and plugin ID `dev.gradle.toolkit.<module-name>`.

### Requirement: Catalog entry metadata

Every catalog entry SHALL record a purpose, module type, owner or maintainer, and lifecycle status.

#### Scenario: Review a catalog entry

- **WHEN** a maintainer looks up a module in the catalog
- **THEN** its purpose, module type, owner and lifecycle status are all stated.

### Requirement: Lifecycle status

Each module SHALL be tracked as exactly one of `scaffolded`, `in development`, `implemented`, `validated` or `released`.
Catalog presence MUST NOT be presented as implementation, and scaffolded modules MUST be marked as not production-ready.

#### Scenario: Read a scaffolded module's documentation

- **WHEN** a consumer opens the documentation of a scaffolded module
- **THEN** it states that the module is a scaffold and not production-ready.

### Requirement: Release readiness

A module SHALL be released only after its requirements, tests, documentation and compatibility expectations are
satisfied.

#### Scenario: Module lacks functional tests

- **WHEN** an implemented plugin has no functional tests for its supported behavior
- **THEN** it is not moved to `released`.

### Requirement: Module boundaries

A module SHALL represent a coherent reusable capability, not merely mirror a task name. Overlap between modules SHALL be
resolved through clear boundaries, consolidation or an explicit recorded decision.

#### Scenario: Overlapping modules

- **WHEN** implementation discovery shows two catalog modules covering the same behavior
- **THEN** an OpenSpec change records whether they are consolidated or how their boundary is drawn.

### Requirement: Documented plugin surface

Each implemented plugin SHALL document its plugin ID, purpose, module type, upstream plugins, extension properties,
tasks with inputs and outputs, defaults, prerequisites, customization points, limitations and usage examples.

#### Scenario: Consumer configures a plugin from its documentation

- **WHEN** a consumer reads an implemented plugin's documentation
- **THEN** it can apply and configure the plugin without reading its source.

## Initial module catalog

| Category      | Modules                                                                                                                                |
|---------------|----------------------------------------------------------------------------------------------------------------------------------------|
| git           | `git-metadata`, `git-versioning`, `git-changelog`, `git-validation`, `git-hooks`                                                       |
| ci-cd         | `ci-detection`, `build-metadata`, `release-automation`                                                                                 |
| project       | `properties-extractor`, `properties-validator`, `environment-config`, `project-report`                                                 |
| dependency    | `dependency-policy`, `dependency-locking`, `dependency-updates`, `dependency-report`, `dependency-security`, `license-compliance`      |
| testing       | `test-conventions`, `integration-test`, `test-reporting`, `test-coverage`, `test-retry`, `test-fixtures`                               |
| quality       | `code-quality`, `static-analysis`, `license-header`, `documentation-check`                                                             |
| build         | `build-cache`, `build-performance`, `build-reproducibility`, `build-compatibility`, `task-aliases`                                     |
| security      | `secret-detection`, `sbom-generation`, `artifact-signing`, `build-provenance`                                                          |
| publishing    | `maven-publishing`, `artifact-publishing`, `container-publishing`, `helm-publishing`                                                   |
| container     | `docker-conventions`, `container-security`                                                                                             |
| documentation | `readme-generator`, `api-documentation`                                                                                                |
| utilities     | `file-operations`, `archive-operations`, `data-operations`, `process-execution`                                                        |
| conventions   | `java-application`, `java-library`, `spring-boot-application`, `spring-boot-library`, `ci-cd-standard`, `release-standard`, `settings` |

The per-module register (strategy, planned implementation, status) is `docs/plugin-catalog.md`. Its strategies refine
the module types in `toolkit-foundation`: `COMPOSITE_PLUGIN` is a composite convention plugin;
`EXISTING_PLUGIN_WRAPPER`, `EXISTING_TOOL_WRAPPER` and `GRADLE_CORE_EXTENSION` are wrapper/convention plugins;
`JAVA_LIBRARY_ADAPTER`, `CUSTOM_ADAPTER` and `CUSTOM_IMPLEMENTATION` plugins are custom utility plugins.

## Status

All 56 modules are `implemented`. None is `validated` or `released`: that needs a compatibility matrix and a release.
`docs/plugin-catalog.md` does not yet record an owner per module.
