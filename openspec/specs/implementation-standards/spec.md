# Implementation Standards Specification

## Purpose

Define the engineering, configuration-cache, diagnostic and security rules that every toolkit plugin, task and library
implementation follows.

## Requirements

### Requirement: Test framework

Java modules SHALL use JUnit 5 on JUnit Platform.

#### Scenario: Run module tests

- **WHEN** a module's `test` task runs
- **THEN** its tests are discovered and executed through JUnit Platform.

### Requirement: Plugin functional tests

Gradle plugin modules SHALL use Gradle TestKit for functional tests where plugin behavior is involved.

#### Scenario: Test observable plugin behavior

- **WHEN** a plugin registers tasks or changes build behavior
- **THEN** a TestKit test applies it to a test build and asserts task outcomes and outputs, not only implementation
  classes.

### Requirement: Test runtime launcher

The JUnit Platform launcher SHALL be present on test runtime classpaths. Current baseline: JUnit Jupiter 5.11.4 and
Platform Launcher 1.11.4.

#### Scenario: Upgrade JUnit

- **WHEN** the JUnit version is upgraded
- **THEN** the launcher version is aligned with it centrally.

### Requirement: Typed and lazy task configuration

Custom tasks SHALL be registered lazily and use typed `Provider`/`Property` APIs, including list, map, directory and
file properties as appropriate. Required services such as `ExecOperations`, `FileSystemOperations` or
`ArchiveOperations` SHALL be injected.

#### Scenario: Property set after plugin application

- **WHEN** a consumer sets an extension property after the plugin is applied
- **THEN** the task uses the consumer's value at execution.

### Requirement: Declared task inputs and outputs

Task-backed work SHALL be modeled as Gradle tasks with correctly annotated inputs and outputs, so that up-to-date checks
and caching are correct.

#### Scenario: Re-run with unchanged inputs

- **WHEN** a task with declared outputs runs again with unchanged inputs
- **THEN** Gradle reports it as up to date or restores it from cache.

### Requirement: Task action isolation

Task actions MUST NOT access `Project`, `Settings`, script objects or live model containers. Only simple immutable
values or providers SHALL be captured during configuration for use at execution.

#### Scenario: Task needs project paths

- **WHEN** a task needs the list of project paths
- **THEN** the paths are computed as strings during configuration and the action uses only those strings.

### Requirement: Configuration-cache verification

Functional tests for custom tasks and plugins SHALL verify both configuration-cache storage on the first run and reuse
on a subsequent run for supported workflows.

#### Scenario: Run the same build twice

- **WHEN** a supported workflow runs twice with configuration cache enabled and unchanged inputs
- **THEN** the first run stores an entry without problems and the second run reuses it.

### Requirement: No eager resolution or work

Plugins SHALL NOT resolve dependency configurations, traverse large build models, or perform filesystem or process work
eagerly during configuration.

#### Scenario: Run the help task

- **WHEN** a consumer with the plugin applied runs `help`
- **THEN** the plugin causes no dependency resolution and no external process.

### Requirement: Gradle public APIs only

Plugins SHALL use supported public Gradle and upstream plugin APIs, and MUST NOT rely on internal classes, reflection or
undocumented implementation details.

#### Scenario: Configure an upstream plugin

- **WHEN** a wrapper plugin configures an upstream plugin
- **THEN** it reacts to that plugin being applied and uses its public extension and task APIs.

### Requirement: Explicit task relationships

Task ordering and dependencies SHALL be represented explicitly in the task graph, through input/output wiring or
declared relationships.

#### Scenario: Task consumes another task's output

- **WHEN** one task consumes a file produced by another
- **THEN** running the consumer alone causes the producer to run first.

### Requirement: Extension conventions

Each configurable plugin SHALL expose one clearly namespaced extension with typed properties, conventions for defaults,
and explicit validation. Untyped maps MUST NOT be the primary configuration contract.

#### Scenario: Use defaults

- **WHEN** a consumer applies a plugin without configuring its extension
- **THEN** the documented defaults apply.

### Requirement: Single-purpose tasks

Each task SHALL model one unit of work and MUST NOT rely on hidden mutable static state. Discovery, validation,
transformation and publication SHALL be split when that improves incremental behavior or diagnostics.

#### Scenario: Validate without publishing

- **WHEN** a capability both validates and publishes
- **THEN** a consumer can run validation without triggering publication.

### Requirement: Reproducible outputs

Task outputs SHALL be deterministic for identical inputs and tool versions where possible, and omit timestamps, absolute
paths and machine-specific values unless these are part of the output contract. Only deterministic, relocatable tasks
SHALL be marked cacheable.

#### Scenario: Build in two directories

- **WHEN** a cacheable task runs with identical inputs in two different checkout directories
- **THEN** its outputs are identical.

### Requirement: Actionable diagnostics

Failures SHALL identify the relevant task, configuration or input, its source when known, and how to correct it.
Failures MUST NOT be swallowed, and required work MUST NOT be silently skipped.

#### Scenario: Invalid configuration value

- **WHEN** a consumer supplies an invalid extension value
- **THEN** the build fails with a message naming the property, the problem and the expected correction.

#### Scenario: Missing optional prerequisite

- **WHEN** an optional integration's tool or credential is unavailable
- **THEN** the message names the missing prerequisite.

### Requirement: Third-party encapsulation

Public APIs SHALL avoid leaking JGit or other third-party implementation types unless an explicit API decision approves
it.

#### Scenario: Review a public method signature

- **WHEN** a public API method is added
- **THEN** its parameters, return type and declared exceptions are toolkit-owned, JDK or Gradle public types.

### Requirement: Documentation

Each implemented module SHALL document purpose, plugin ID/API, configuration, examples, supported Gradle/JDK versions,
prerequisites, failure modes and limitations.

#### Scenario: Change module behavior

- **WHEN** a change alters a module's documented behavior
- **THEN** its documentation and examples are updated in the same change.

### Requirement: Secret protection

Plugins and libraries MUST NOT log or write to reports any secrets, tokens, passwords, private keys or
credential-bearing URLs.

#### Scenario: Operation with credentials fails

- **WHEN** an operation using a credential-bearing URL fails
- **THEN** the error output contains no credential value.

### Requirement: Opt-in privileged operations

Publishing, signing and deployment SHALL require explicit opt-in and use least-privilege credentials.

#### Scenario: Run a normal build

- **WHEN** a consumer runs `build` with a publishing or signing plugin applied but not opted in
- **THEN** nothing is published, signed or deployed.

### Requirement: Safe process execution

External processes SHALL run only during task execution, use argument lists rather than shell string concatenation where
possible, validate inputs, and handle timeouts and exit codes.

#### Scenario: Argument contains shell metacharacters

- **WHEN** an input value contains spaces or shell metacharacters
- **THEN** it reaches the process as a single literal argument.

#### Scenario: Process fails or hangs

- **WHEN** a process exits with an unexpected code or exceeds its timeout
- **THEN** the task fails with a diagnostic that identifies the command and the cause.

### Requirement: Safe file and archive operations

File operations SHALL define path boundaries and prevent path traversal, unsafe archive extraction and unintended
deletion.

#### Scenario: Extract a malicious archive

- **WHEN** an archive entry resolves outside the extraction directory
- **THEN** extraction fails and no file is written outside that directory.

### Requirement: Auditable dependency and security checks

Dependency updates and security scans SHALL be explicit tasks that produce clear reports.

#### Scenario: Run a security scan

- **WHEN** a consumer invokes a scan task
- **THEN** it produces a report of findings without modifying the project's dependencies.

### Requirement: Verifiable supply-chain claims

SBOM, signing and provenance features SHALL preserve traceability to the artifacts they describe and MUST NOT claim
guarantees that were not verified.

#### Scenario: Provenance value cannot be verified

- **WHEN** a provenance value cannot be determined or verified
- **THEN** the output omits it or marks it as unverified.

### Requirement: Declared configuration-cache exceptions

A task wrapping an upstream tool that cannot support configuration cache SHALL declare itself incompatible with a
reason, be documented as an exception, and run only when explicitly requested. No task in the default `build` or `check`
lifecycle SHALL use this exception.

#### Scenario: Run an exempt audit task

- **WHEN** a consumer runs an exempt task with configuration cache enabled
- **THEN** the task completes, the cache entry is discarded, and other builds still reuse the cache.

### Requirement: No silent passes

A plugin that checks something SHALL fail or warn when its configuration cannot take effect or there is unexpectedly
nothing to check, and a functional test SHALL cover this.

#### Scenario: Configured check has no effect

- **WHEN** a consumer configures a check in a way that can never match or run
- **THEN** the build fails or warns and says how to correct it.
