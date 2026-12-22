# Gradle Build Toolkit

## Requirements, Purpose, Strategy & Architecture

**Project:** `gradle-build-toolkit`\
**Document type:** Product requirements and architecture baseline\
**Status:** Proposed baseline --- maintain through OpenSpec\
**Build runtime/toolchain:** JDK 21, set once by `toolkitJavaVersion`\
**Gradle wrapper target:** Gradle 9.9.4\
**Build script DSL:** Groovy\
**Initial versioning model:** One common toolkit version\
**Testing:** JUnit 5 and Gradle TestKit

This document explains why the toolkit exists, what it provides, how it
is structured, and the engineering rules governing its evolution. It is
an orientation and requirements reference for maintainers and
contributors.

------------------------------------------------------------------------

## 1. Executive summary

Gradle Build Toolkit is a centrally maintained ecosystem of reusable
Gradle plugins and supporting libraries. It turns recurring build,
quality, testing, dependency, security, publishing, metadata and
convention practices into consistent capabilities that can be adopted
across multiple Gradle projects.

It is not one large all-or-nothing plugin. Consumers can apply a focused
plugin for one capability or a higher-level convention plugin for a
coherent project profile.

The initial architecture contains **56 plugin modules in 13 categories
and 11 shared libraries**. The repository scaffold establishes intended
module boundaries and placeholders; it does not mean every module is
implemented or production-ready.

The engineering strategy is to reuse mature upstream plugins and
libraries, add toolkit-owned adapters and conventions, hide third-party
implementation details behind stable APIs, and make lazy, typed,
configuration-cache-compatible Gradle design mandatory.

## 2. Purpose, goals and non-goals

### 2.1 Purpose

Provide a common, versioned build-tooling foundation that reduces
duplicated build logic, makes project setup predictable, and lets build
capabilities evolve centrally rather than requiring every consuming
project to solve the same problems independently.

### 2.2 Goals

- Standardize recurring practices across Java, library, application,
  Spring Boot, CI/CD and publishing projects.
- Offer small, focused plugins with clear responsibilities and
  independently understandable behavior.
- Offer composite convention plugins that combine lower-level
  capabilities into documented project profiles.
- Centralize reusable implementation in shared libraries rather than
  duplicating logic.
- Prefer proven upstream tools; add toolkit value through integration,
  configuration, policy and consistent APIs.
- Make plugin behavior predictable, documented, testable and safe in
  large builds.
- Treat Gradle configuration cache and lazy configuration as
  first-class requirements.
- Support internal Maven-compatible repository publishing and
  consumption.
- Use one common toolkit version initially.

### 2.3 Non-goals

- Reimplement mature static analyzers, test engines, scanners or
  container tools when suitable upstream solutions exist.
- Force every consumer to apply every plugin or adopt a monolithic
  convention.
- Perform repository inspection, network access, process execution or
  filesystem mutation merely because a plugin is applied.
- Embed application business logic in the toolkit.
- Guarantee every historical Gradle/JDK combination in the first
  release.
- Require an AI agent for requirements management or implementation.

## 3. Product vision and design principles

### 3.1 Layered, not monolithic

Separate reusable mechanisms from Gradle-facing integration and
higher-level project policy. Libraries hold reusable logic; focused
plugins expose capabilities; composite conventions assemble supported
practices.

### 3.2 Reuse before reinvention

Evaluate established Gradle plugins and libraries before implementing a
capability. Prefer integration over forking or duplicating an engine.

### 3.3 Toolkit-owned abstractions

Keep third-party types behind toolkit-owned APIs unless exposing them is
a deliberate compatibility decision. Adapters should allow
implementation replacement with limited consumer impact.

### 3.4 Lazy and deterministic behavior

Plugin application should register extensions, tasks and conventions.
Expensive work belongs in task execution or explicitly invoked services.

### 3.5 Composable defaults

Provide sensible conventions and documented override points. Make strict
policy explicit rather than hiding it in defaults.

### 3.6 Small public surface

Avoid speculative frameworks and unnecessary extension points. Build
abstractions around real reuse needs.

## 4. Functional and non-functional requirements

  ------------------------------------------------------------------------------
ID Requirement
  ----------------------------------- ------------------------------------------
FR-001 Provide focused plugins for the capability
catalog in this document.

FR-002 Use plugin IDs under
`dev.gradle.toolkit.<module-name>`.

FR-003 Give every plugin a clear responsibility,
documented configuration surface and
defined task behavior.

FR-004 Place genuinely reusable logic in
dedicated shared library modules.

FR-005 Compose higher-level convention plugins
from focused toolkit and/or upstream
plugins.

FR-006 Allow focused plugins to be applied
independently.

FR-007 Document defaults, prerequisites and
customization points.

FR-008 Represent task-backed work as Gradle tasks
with declared inputs and outputs.

FR-009 Provide unit and functional tests for
supported behavior.

FR-010 Publish consumable artifacts and plugin
markers to an internal Maven-compatible
repository.

FR-011 Use a common toolkit version initially.

FR-012 Document supported Gradle/JDK
compatibility and release changes.
  ------------------------------------------------------------------------------

### 4.1 Operational requirements

- No unexpected network calls or external processes during
  configuration.
- No eager resolution or large model traversal without a clear need.
- Tasks must be repeatable to the extent supported by the underlying
  operation.
- Failures must identify the relevant task, configuration or input and
  offer actionable diagnostics.
- Secrets must never be printed; optional integrations must explain
  missing prerequisites clearly.

## 5. Architecture and dependency direction

### 5.1 Logical layers

  ----------------------------------------------------------------------------
Layer Responsibility Examples
  ----------------------- ----------------------- ----------------------------
Consumer build Applies focused plugins Application or library build
or convention profiles  
and supplies            
project-specific        
values.

Composite conventions Compose capabilities    `spring-boot-application`,
into project profiles.  `java-library`

Focused plugins Expose one capability   `git-metadata`, `test-retry`
through extensions,     
tasks and lifecycle     
integration.

Shared libraries Contain reusable domain `git-utils`, `json-utils`
logic and adapters.

Upstream tools Provide mature JGit and selected Gradle
underlying engines and plugins
integrations.

Gradle platform Provides plugin Gradle 9.9.4 target
lifecycle, providers,   
task model and          
execution.
  ----------------------------------------------------------------------------

### 5.2 Dependency direction

Preferred direction:

`Consumer → optional composite convention → focused plugins → shared libraries and upstream tools → Gradle runtime`

Shared libraries must not depend on concrete plugin implementation
classes. Avoid cyclic dependencies between plugins. Composite
conventions may depend on multiple focused plugins; focused plugins may
depend on shared libraries and upstream plugins.

### 5.3 Four module types

  -----------------------------------------------------------------------
Module type Purpose Characteristics
  ----------------------- ----------------------- -----------------------
Adapter library Wraps a third-party Toolkit-owned API;
library or reusable implementation hidden;
mechanism. minimal Gradle
coupling.

Wrapper/convention Integrates and Consistent defaults;
plugin configures an upstream does not reimplement
plugin or established the engine.
capability.

Custom utility plugin Provides a Typed task properties
toolkit-specific task and declared
or capability not inputs/outputs.
adequately covered      
upstream.

Composite convention Combines other plugins Composition; documented
plugin into a project profile. applied plugins and
defaults.
  -----------------------------------------------------------------------

### 5.4 Conceptual flow

`Consumer project → optional composite convention → focused toolkit plugins → shared toolkit libraries and upstream plugins/libraries → Gradle runtime`

Not every plugin needs every layer.

## 6. Plugin taxonomy and catalog

The initial catalog is intentionally broad so the intended ecosystem and
module boundaries are visible upfront. Catalog presence does not imply
implementation status. Track each module as scaffolded, in development,
implemented, validated or released.

  -----------------------------------------------------------------------
Category Plugin modules
  ----------------------------------- -----------------------------------
Git                                 `git-metadata`; `git-versioning`;
`git-changelog`; `git-validation`;
`git-hooks`

CI/CD                               `ci-detection`; `build-metadata`;
`release-automation`

Project                             `properties-extractor`;
`properties-validator`;
`environment-config`;
`project-report`

Dependency                          `dependency-policy`;
`dependency-locking`;
`dependency-updates`;
`dependency-report`;
`dependency-security`;
`license-compliance`

Testing                             `test-conventions`;
`integration-test`;
`test-reporting`; `test-coverage`;
`test-retry`; `test-fixtures`

Quality                             `code-quality`; `static-analysis`;
`license-header`;
`documentation-check`

Build                               `build-cache`; `build-performance`;
`build-reproducibility`;
`build-compatibility`;
`task-aliases`

Security                            `secret-detection`;
`sbom-generation`;
`artifact-signing`;
`build-provenance`

Publishing                          `maven-publishing`;
`artifact-publishing`;
`container-publishing`;
`helm-publishing`

Container                           `docker-conventions`;
`container-security`

Documentation                       `readme-generator`;
`api-documentation`

Utilities                           `file-operations`;
`archive-operations`;
`data-operations`;
`process-execution`

Conventions                         `java-application`; `java-library`;
`spring-boot-application`;
`spring-boot-library`;
`ci-cd-standard`; `release-standard`;
`settings`
  -----------------------------------------------------------------------

### 6.1 Plugin ID and governance

Plugin IDs follow `dev.gradle.toolkit.<module-name>`. Published IDs are compatibility-sensitive public
identifiers.

- Every catalog entry needs a purpose, module type, owner/maintainer
  and lifecycle status.
- Create a module for a coherent reusable capability, not merely to
  mirror a task name.
- Resolve overlap through clear boundaries, consolidation or an
  explicit decision.
- Mark scaffolded modules clearly as not production-ready.
- Release only after requirements, tests, documentation and
  compatibility expectations are satisfied.

## 7. Shared library architecture

  -----------------------------------------------------------------------
Library Primary responsibility
  ----------------------------------- -----------------------------------
`git-utils`                         Git repository metadata and
operations behind toolkit-owned
abstractions.

`properties-utils`                  Loading and resolving structured
property sets.

`metadata-utils`                    Common build, project, artifact and
environment metadata models.

`file-utils`                        Reusable filesystem operations with
explicit paths and predictable
behavior.

`json-utils`                        JSON parsing, serialization and
transformation.

`yaml-utils`                        YAML parsing, serialization and
transformation.

`process-utils`                     Controlled process execution; never
during plugin configuration.

`archive-utils`                     Archive creation, extraction and
inspection.

`version-utils`                     Version parsing, comparison and
derivation.

`environment-utils`                 Environment and CI environment
detection.

`validation-utils`                  Reusable validation rules, result
models and diagnostics.
  -----------------------------------------------------------------------

### 7.1 Library API requirements

- Keep public APIs small, cohesive and toolkit-owned.
- Keep implementation packages internal; do not promise compatibility
  for implementation classes.
- Avoid exposing `Project`, `ProjectInternal` or Gradle internals from
  general-purpose libraries.
- Prefer standard Java types such as `java.nio.file.Path` for
  general-purpose APIs.
- Define explicit result and error contracts instead of ambiguous null
  behavior.
- Keep third-party dependencies internal wherever practical.

### 7.2 Git adapter baseline

Use **Eclipse JGit directly behind `git-utils`**. Grgit is not the
selected foundation. Native Git CLI may be considered for operations
better suited to the executable, such as hook installation, but
execution must be isolated and explicit.

Initial public API direction:

- `GitProvider.openRepository(Path)`
- `GitRepository.getMetadata()`
- `GitRepository.getCurrentBranch()`
- `GitRepository.getLatestCommit()`
- `GitRepository.getCommits(int)`
- `GitRepository.getTags()`
- `GitRepository.hasUncommittedChanges()`

Keep JGit-specific types in an internal package such as `internal.jgit`.
Define behavior for non-repository paths, detached HEAD, shallow clones,
missing tags and inaccessible repositories in the `git-utils` change
specification.

## 8. Plugin design and implementation standards

### 8.1 Plugin application

Register extensions, tasks and conventions. Use plugin lifecycle
callbacks to integrate upstream plugins. Do not perform the actual work
during plugin application.

### 8.2 Public surface

Document plugin ID, purpose, module type, upstream plugins, extension
properties, tasks, inputs/outputs, defaults, prerequisites, limitations
and examples.

### 8.3 Upstream integration

Use supported public extension and task APIs. Avoid internal classes,
reflection and undocumented implementation assumptions. Pin compatible
upstream versions centrally.

### 8.4 Diagnostics

Explain what is invalid, where it came from when known, and how to
correct it. Do not swallow failures or silently skip required work.

### 8.5 Avoid over-generalization

Do not create frameworks or abstractions without demonstrated reuse.
Prefer a direct maintainable implementation.

## 9. Gradle engineering standards

  -----------------------------------------------------------------------
ID Requirement
  ----------------------------------- -----------------------------------
GR-001 Use Gradle public APIs; avoid
Gradle internal implementation
APIs.

GR-002 Use lazy task registration and
configuration APIs.

GR-003 Use `Provider` and typed
`Property`, `ListProperty`,
`MapProperty`, `DirectoryProperty`
and `RegularFileProperty` APIs as
appropriate.

GR-004 Declare task inputs and outputs
with the correct annotations.

GR-005 Task actions must not reach back
into `Project`, `Settings`, script
objects or live model containers.

GR-006 Inject supported services such as
`ExecOperations`,
`FileSystemOperations` or
`ArchiveOperations` when needed.

GR-007 Avoid eager dependency resolution
and eager filesystem/process work
during configuration.

GR-008 Design for configuration-cache
compatibility and verify cache
reuse.

GR-009 Use Java toolchains for compilation
and tests.

GR-010 Represent task ordering and
dependencies explicitly in the task
graph.
  -----------------------------------------------------------------------

### 9.1 Configuration-cache rule

Capture only simple immutable values during configuration when execution
needs them. Do not capture Gradle script or model objects in task
actions. For example, compute a sorted list of project paths during
configuration and pass those strings to a task; do not call
`allprojects` from a `doLast` closure.

### 9.2 Reproducibility and caching

- Make outputs deterministic for identical declared inputs and tool
  versions where possible.
- Avoid timestamps, absolute paths and machine-specific values unless
  they are part of the output contract.
- Declare inputs and outputs for correct up-to-date and cache
  behavior.
- Use `@CacheableTask` only when the task is genuinely deterministic
  and relocatable.

## 10. Configuration, extension and task conventions

### Extensions

Use a clear namespaced extension per plugin, typed Gradle properties,
conventions and explicit validation. Avoid untyped maps as the primary
configuration contract.

### Tasks

Model one unit of work per task. Split discovery, validation,
transformation and publication when that improves incremental behavior
or diagnostics. Avoid hidden mutable static state.

### Build logic

Use `build-logic` for conventions needed to build the toolkit itself.
Reusable published capabilities belong in plugin and library modules.

### Dependency versions

Centralize versions where practical. Gradle automatically imports
`gradle/libs.versions.toml` as the default `libs` catalog; do not
redundantly import it in `settings.gradle`.

## 11. Testing and quality strategy

  -----------------------------------------------------------------------
Test layer Purpose Tools
  ----------------------- ----------------------- -----------------------
Unit Pure library logic, JUnit 5
parsers, validators and
models.

Plugin functional Application, Gradle TestKit + JUnit
extensions, task 5
registration, outcomes  
and outputs.

Integration Interactions with TestKit and temporary
plugins, tools, fixtures
filesystems, processes  
and repositories.

Compatibility Supported Gradle/JDK TestKit / CI matrix
and upstream plugin     
versions.

Configuration cache Cache storage and reuse Gradle configuration
across invocations. cache

Publication Artifacts, plugin Local Maven repo / test
markers and consumer consumer
resolution.
  -----------------------------------------------------------------------

### 11.1 Quality gates

- All module tests pass before a change is complete.
- Functional tests verify observable plugin behavior, not only
  implementation classes.
- Configuration-cache-sensitive plugins are tested on first run and
  subsequent cache reuse.
- Formatting, static analysis and documentation checks are applied
  consistently.
- Tests must not depend on local Git state, credentials, home
  directory or network unless explicitly modeling them.

### 11.2 Test dependency baseline

Use JUnit 5 and Gradle TestKit. Ensure the JUnit Platform launcher is
present on the test runtime classpath when required by the selected
Gradle/JUnit combination. Align JUnit and launcher versions centrally.

## 12. Versioning, compatibility and publishing

### 12.1 Versioning

All toolkit modules initially share one common version. This simplifies
coordinated changes and release management while the ecosystem is young.
Consider independent versioning only if a demonstrated need justifies
the added complexity and a migration plan exists.

### 12.2 Compatibility policy

- Declare supported Gradle versions and Java runtime/toolchain
  requirements per release.
- Treat plugin IDs, extension property names and documented task
  behavior as public compatibility surfaces.
- Use semantic versioning: breaking public changes require a major
  version; compatible features use minor versions; compatible fixes
  use patch versions.
- Document upstream plugin/library constraints and security updates.
- Test the minimum and primary supported Gradle versions before
  release.

### 12.3 Publishing

Publish plugin artifacts, plugin marker artifacts and shared library
artifacts to an internal Maven-compatible repository. Supply credentials
through secure environment or CI mechanisms, never source control.

A release should validate version consistency, run quality gates,
publish to staging/test where available, verify consumer resolution and
then publish the approved release. Repository endpoints, credentials and
signing policy are environment-specific decisions.

## 13. Security, reliability and maintainability

- Never log secrets, tokens, passwords, private keys or
  credential-bearing URLs.
- Use least-privilege credentials and explicit opt-in for publishing,
  signing and deployment.
- Use argument lists rather than shell string concatenation for
  external processes where possible; validate inputs and handle
  timeouts and exit codes.
- Define path boundaries for file operations; prevent unsafe archive
  extraction, path traversal and unintended deletion.
- Make dependency updates and security scans explicit, auditable tasks
  with clear reports.
- Preserve traceability for SBOM, signing and provenance features; do
  not claim guarantees not actually verified.
- Document prerequisites and failure modes for local executables,
  network access and credentials.

## 14. Repository structure and developer workflow

  -----------------------------------------------------------------------
Path Purpose
  ----------------------------------- -----------------------------------
`build-logic/`                      Included build containing
convention plugins and build
infrastructure.

`docs/`                             Architecture, catalog, development,
testing, publishing, versioning and
migration guidance.

`examples/`                         Consumer examples demonstrating
plugin usage.

`gradle/`                           Wrapper support and version
catalog.

`libraries/`                        Shared toolkit library modules.

`plugins/`                          Focused and composite plugin
modules.

`openspec/`                         Project context, baseline
specifications and change
proposals/design/tasks.
  -----------------------------------------------------------------------

### 14.1 Developer workflow

1. Read the relevant baseline specification and module documentation.
2. Create an OpenSpec change for a new capability or material behavior
   change.
3. Write the proposal, design and implementation tasks before changing
   code.
4. Implement manually or with an optional coding assistant; OpenSpec
   does not require an agent.
5. Run focused unit/functional tests, then broader build and
   configuration-cache checks.
6. Update documentation and examples with behavior changes.
7. Validate the OpenSpec change, review the diff and archive the
   completed change.

### 14.2 Build baseline

The current toolkit development baseline is JDK 21, Gradle wrapper 9.9.4
and Groovy DSL. The Java version is set in one place, `toolkitJavaVersion`
in `gradle.properties`. This does not automatically require every consumer
application to use that version. Consumer toolchain requirements are defined
by the plugin or convention.

## 15. Implementation roadmap

  --------------------------------------------------------------------------------------
Phase Focus Expected outcome
  ------------------------------ ----------------------- -------------------------------
0 --- Foundation Repository conventions, Reliable development
version catalog, build environment.
logic, test baseline,   
OpenSpec and CI gates.

1 --- Shared libraries Start with `git-utils`; Stable reusable foundations.
add other libraries as  
real consumers require  
them.

2 --- First focused plugins Implement Proven
`git-metadata` and library-to-plugin-to-consumer
small plugins using pattern.
shared Git APIs.

3 --- Core utility/project Properties, metadata, Reusable foundational
file, JSON/YAML, capabilities.
environment and         
validation.

4 --- Integrate mature Consistent engineering
Quality/testing/dependencies upstream tools behind practices.
consistent              
configuration.

5 --- Security/publishing/CI Supply-chain, Delivery automation.
publishing, release and
CI metadata             
capabilities.

6 --- Composite conventions Compose validated Convenient project adoption.
plugins into Java,      
Spring Boot and CI/CD   
profiles.

7 --- Release hardening Compatibility matrix, First supported internal
docs, internal release.
publishing and consumer
verification.
  --------------------------------------------------------------------------------------

**Recommended first implementation slice:** `git-utils`, followed by
`git-metadata`. This validates the adapter-library and focused-plugin
patterns before the wider catalog is implemented.

## 16. Acceptance criteria

- The repository builds using the documented JDK and Gradle wrapper
  baseline.
- Every included module has a clear purpose, type, owner and lifecycle
  status.
- Plugin IDs are unique and follow the agreed namespace.
- Shared library APIs are toolkit-owned and do not unnecessarily
  expose upstream types.
- Focused plugins are independently usable; composite conventions are
  demonstrably compositional.
- Plugin application performs no unexpected expensive or
  side-effecting work.
- Custom tasks use typed properties and declare inputs/outputs
  appropriately.
- Representative builds pass with configuration cache enabled and
  reuse it on a subsequent invocation.
- Unit, functional and integration tests cover implemented public
  behavior.
- Documentation includes configuration examples and known limitations.
- A consumer can resolve and use artifacts from the intended internal
  repository.
- Release notes and compatibility declarations accompany published
  versions.

## 17. OpenSpec governance

OpenSpec is the requirements and change-management system for this
repository. It is used manually and may optionally be assisted by Claude
Code or another tool; an AI agent is not a prerequisite.

### 17.1 Source of truth

Accepted specifications under `openspec/specs` describe intended current
behavior. A change proposal explains why a change is needed, design
explains how it will be achieved, and tasks list implementation and
verification work.

### 17.2 Suggested specification areas

- **Toolkit foundation:** purpose, layers, module types and dependency
  direction.
- **Plugin catalog:** categories, IDs, responsibilities and lifecycle.
- **Shared libraries:** boundaries, API rules and adapter strategy.
- **Implementation standards:** lazy configuration, typed tasks and
  configuration cache.
- **Testing and publishing:** quality gates, compatibility, release
  and repository expectations.

### 17.3 Change lifecycle

For each meaningful capability:

`propose → design → tasks → validate → implement → test → update specifications → archive`

Do not silently change accepted architecture in code; record the
decision and rationale in OpenSpec.

## 18. Decisions, assumptions and open questions

### 18.1 Current baseline

  -----------------------------------------------------------------------------
Area Current baseline
  ----------------------------------- -----------------------------------------
Project                             `gradle-build-toolkit`

Build DSL Groovy

JDK 21

Gradle wrapper 9.9.4

Plugin namespace                    `dev.gradle.toolkit.<module-name>`

Initial catalog 56 plugins across 13 categories

Shared libraries 11

Git implementation Eclipse JGit behind `git-utils`; Grgit
not selected as foundation

Testing JUnit 5 and Gradle TestKit

Versioning One common toolkit version initially

Publishing Internal Maven-compatible repository
expected

Configuration cache                 Architectural requirement
-----------------------------------------------------------------------------

### 18.2 Decisions still to confirm

- Supported Gradle and Java compatibility matrix for published
  releases.
- Internal Maven repository URL, credential mechanism and release
  permissions.
- Whether signing is mandatory for all releases and the approved
  signing mechanism.
- Exact upstream plugin/library choices and version constraints for
  wrapper plugins.
- Whether all 56 plugin modules remain separate after implementation
  discovery.
- Detailed API contracts and edge-case behavior for each shared
  library.
- Release automation, changelog generation and deprecation policy.

## Appendix A --- Terms

  -----------------------------------------------------------------------
Term Meaning
  ----------------------------------- -----------------------------------
Focused plugin A plugin providing one coherent
capability.

Convention plugin A plugin applying/configuring a set
of conventions or other plugins.

Composite convention A higher-level convention composing
multiple focused capabilities.

Adapter library A library hiding a third-party
implementation behind toolkit-owned
APIs.

Configuration phase Gradle phase for configuring the
build model and registering work.

Execution phase Phase in which selected task
actions run.

Configuration cache Gradle mechanism for reusing
configured build state.

TestKit Gradle functional testing
infrastructure for running builds
from tests.
  -----------------------------------------------------------------------

## Appendix B --- Illustrative consumer usage

Illustrative only. Exact plugin IDs, extension names and properties must
be confirmed by the implemented plugins.

``` groovy
plugins {
    id 'dev.gradle.toolkit.java-application'
    id 'dev.gradle.toolkit.git-metadata'
    id 'dev.gradle.toolkit.test-coverage'
}

// Configure only documented extension properties.
// A convention plugin supplies defaults; focused plugins remain
// independently applicable when a narrower capability is needed.
```

------------------------------------------------------------------------

**End of document**
