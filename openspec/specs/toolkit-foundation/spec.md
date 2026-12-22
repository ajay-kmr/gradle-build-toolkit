# Toolkit Foundation Specification

## Purpose

Define the repository structure and build foundation for the organization-wide Gradle toolkit.

## Requirements

### Requirement: Multi-project repository

The repository SHALL be a Gradle multi-project build with a root project named `gradle-build-toolkit`.

#### Scenario: Configure the repository

- **WHEN** the Gradle build is configured
- **THEN** plugin modules and shared library modules are included as subprojects
- **AND** the root build exposes a module inventory task.

### Requirement: Single Java version setting

The build SHALL compile and test every module with the Java toolchain version set by `toolkitJavaVersion` in the root
`gradle.properties`, currently 21. No other build file SHALL state the version.

#### Scenario: Compile a toolkit module

- **WHEN** a Java-based module is compiled
- **THEN** Gradle selects a toolchain of the configured version.

#### Scenario: Build with another Java version

- **WHEN** only `toolkitJavaVersion` is changed to 25
- **THEN** every module is compiled and tested with Java 25.

### Requirement: Gradle wrapper

The repository SHALL use Gradle wrapper distribution version 9.9.4.

#### Scenario: Run the build from a checkout

- **WHEN** a contributor invokes the checked-in wrapper
- **THEN** the wrapper selects Gradle 9.9.4.

### Requirement: Groovy build DSL

The root and module build scripts SHALL use Groovy DSL.

#### Scenario: Add a build script

- **WHEN** a module or included build is added to the repository
- **THEN** its build and settings scripts are Groovy DSL (`.gradle`) files.

### Requirement: Central dependency versions

The build SHALL centralize dependency versions in `gradle/libs.versions.toml`.

#### Scenario: Resolve a catalog alias

- **WHEN** a subproject references a declared version-catalog alias
- **THEN** Gradle resolves it through the automatically imported `libs` catalog
- **AND** the catalog is not imported a second time with another `from` invocation.

### Requirement: Common initial version

All toolkit modules SHALL initially inherit a common toolkit group and version from root build configuration, with root
properties controlling the defaults.

#### Scenario: Change the toolkit version

- **WHEN** `toolkitVersion` is changed in the root `gradle.properties`
- **THEN** every plugin and library module reports the new version without per-module edits.

### Requirement: Configuration-cache-compatible custom tasks

Custom tasks SHALL be designed to support Gradle configuration cache.

#### Scenario: Print module inventory

- **WHEN** `printModuleInventory` executes
- **THEN** it prints the module paths captured during configuration
- **AND** its execution action does not query `allprojects`, `subprojects`, or other Gradle model objects.

### Requirement: JUnit Platform runtime

Java test tasks using JUnit Platform SHALL have the JUnit Platform launcher available at test runtime.

#### Scenario: Execute the default test suite

- **WHEN** a module's default `test` task starts
- **THEN** the test runtime classpath includes a launcher version aligned with the JUnit 5 dependency baseline (
  currently 1.11.4 for JUnit 5.11.4).

### Requirement: Configuration-cache discipline

Plugin application and task configuration SHALL avoid filesystem/network I/O and process execution. Task actions SHALL
use declared inputs and outputs and avoid capturing Gradle script/model objects. Gradle Provider APIs and injected
services SHOULD be used where applicable.

#### Scenario: Apply a plugin without running its tasks

- **WHEN** a consumer applies a toolkit plugin and runs an unrelated task
- **THEN** the plugin performs no filesystem inspection, network access or process execution.

### Requirement: Layered dependency direction

Dependencies SHALL flow from consumer, to optional composite convention, to focused plugins, to shared libraries and
upstream tools, to the Gradle runtime. Shared libraries MUST NOT depend on concrete plugin implementation classes, and
plugins MUST NOT form dependency cycles.

#### Scenario: Library needs plugin behavior

- **WHEN** a shared library needs logic that currently lives in a plugin module
- **THEN** the logic is moved into a shared library
- **AND** the library does not declare a dependency on the plugin module.

#### Scenario: Two plugins need the same logic

- **WHEN** two plugins need the same reusable logic
- **THEN** they share it through a library or one-way plugin composition, not a cyclic dependency.

### Requirement: Defined module types

Every module SHALL be classified as exactly one of: adapter library, wrapper/convention plugin, custom utility plugin,
or composite convention plugin.

#### Scenario: Classify a new module

- **WHEN** a module is proposed
- **THEN** its proposal states its module type
- **AND** a custom utility plugin explains why upstream tools do not adequately cover the capability.

### Requirement: Build logic separation

Conventions needed only to build the toolkit SHALL live in the `build-logic` included build. Reusable published
capabilities SHALL live in `plugins/` or `libraries/` modules.

#### Scenario: Add a convention used by consumers

- **WHEN** a convention is intended for consuming projects
- **THEN** it is implemented in a published module and not in `build-logic`.

### Requirement: Complete checkout

Every module included by the root settings SHALL be present in version control, so a fresh checkout builds with the
documented JDK and wrapper alone.

#### Scenario: Build a fresh clone

- **WHEN** a contributor clones the repository and runs `./gradlew build` with a JDK of the configured version available
- **THEN** all included plugin and library modules are present and the build succeeds.

### Requirement: Consumer Java version independence

The toolkit's own Java version SHALL NOT by itself dictate the Java version of consumer application code. Consumer
toolchain requirements SHALL be defined and documented by the plugin or convention that imposes them.

#### Scenario: Consumer targets another Java version

- **WHEN** a consumer configures a different toolchain for its own application code
- **THEN** toolkit plugins do not override it unless an applied plugin documents that requirement.

### Requirement: Architecture changes go through OpenSpec

New capabilities and material behavior or architecture changes SHALL be recorded in an OpenSpec change with proposal,
design and tasks before code is changed. The workflow MUST be usable manually, without an AI agent.

#### Scenario: Change accepted architecture

- **WHEN** a contributor needs to deviate from an accepted specification
- **THEN** the decision and rationale are recorded in an OpenSpec change before implementation
- **AND** the specifications are updated and the change archived once it is complete.
