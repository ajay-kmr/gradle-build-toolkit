# Project Context

## Purpose

`gradle-build-toolkit` is an organization-wide repository for reusable Gradle plugins and utility libraries. It is
intended to standardize common build capabilities across projects while keeping modules independently consumable.

Source requirements: `gradle-build-toolkit-requirements.md` in the repository root. Accepted behavior is maintained in
`openspec/specs/`.

## Goals

- Standardize recurring practices across Java, library, application, Spring Boot, CI/CD and publishing projects.
- Offer small, focused plugins plus composite conventions for documented project profiles.
- Centralize reusable logic in shared libraries; add value through integration, configuration, policy and consistent
  APIs.
- Keep plugin behavior predictable, documented, testable and safe in large builds.

## Non-goals

- Reimplementing mature analyzers, test engines, scanners or container tools.
- Forcing consumers to apply every plugin or a monolithic convention.
- Inspecting repositories, using the network, running processes or changing files merely because a plugin is applied.
- Embedding application business logic.
- Guaranteeing every historical Gradle/JDK combination in the first release.
- Requiring an AI agent for requirements management or implementation.

## Technology baseline

- Java toolchain: 21, set once by `toolkitJavaVersion` in `gradle.properties`.
- Gradle wrapper target: 9.9.4.
- Build script DSL: Groovy.
- Multi-project Gradle build.
- JUnit 5 for tests.
- Gradle TestKit for plugin functional tests.
- Version catalog: `gradle/libs.versions.toml`.
- One common toolkit version initially.
- Internal Maven repository publishing is an intended capability; repository URL and credentials are not yet specified.

## Architectural principles

1. **Reuse first.** Prefer mature upstream Gradle plugins and Java libraries over custom implementations when they meet
   the requirement.
2. **Adapter boundary.** Where a third-party library is used, put it behind an internal adapter API where that improves
   stability and testability.
3. **Stable public API.** Do not expose third-party implementation types from public toolkit APIs.
4. **Wrapper/convention before reinvention.** Prefer thin wrapper and convention plugins that configure established
   tools.
5. **Custom implementation only when justified.** Implement bespoke behavior where no suitable upstream capability
   exists or where organization-specific behavior is required.
6. **Composition.** Build higher-level convention plugins by composing lower-level toolkit plugins and/or upstream
   plugins.
7. **Independent consumption.** Plugin modules should have independent plugin IDs and be independently
   consumable/publishable where appropriate.
8. **Configuration-cache compatibility.** Plugin application and configuration should avoid execution-time access to
   Gradle model objects from task closures.
9. **Lazy configuration.** Use Gradle Provider APIs and lazy properties; avoid eager value resolution where possible.
10. **Task correctness.** Use typed tasks, declared inputs/outputs, and injected Gradle services where appropriate.
11. **No work during configuration.** Applying/configuring a plugin should not perform filesystem/network I/O or launch
    external processes.
12. **Testability.** Use unit tests and TestKit functional tests; validate configuration-cache behavior for custom
    tasks/plugins.
13. **Centralized dependency versions.** Use the version catalog and dependency constraints rather than scattering
    versions.
14. **Incremental implementation.** Keep the complete module catalog visible from the beginning, then implement and
    verify modules in manageable increments without creating duplicate functionality.

15. **Composable defaults.** Provide sensible conventions with documented override points; make strict policy explicit
    rather than hiding it in defaults.
16. **Small public surface.** Avoid speculative frameworks and extension points; build abstractions around real reuse.

## Module types

- **Adapter library** — encapsulates an upstream library behind toolkit-owned APIs (example: `git-utils`).
- **Wrapper/convention plugin** — configures established Gradle plugins or tools using toolkit conventions (example:
  `code-quality`).
- **Custom utility plugin** — provides toolkit-specific behavior not adequately supplied upstream (example:
  `properties-extractor`).
- **Composite convention plugin** — composes lower-level plugins into a standard project setup (example:
  `spring-boot-application`).

Outside the modules, `tools/` has scripts that run before the plugins are available (example: `gradle-workspace`, deprecated in favour of `multi-repo-plugin`).

## Naming

Plugin IDs use the flat convention:

`dev.gradle.toolkit.<module-name>`

Examples:

- `dev.gradle.toolkit.git-metadata`
- `dev.gradle.toolkit.properties-extractor`
- `dev.gradle.toolkit.spring-boot-application`

## Implementation workflow

For each module:

1. Confirm capability and module type.
2. Research/reuse upstream capabilities.
3. Define public API and configuration model.
4. Implement the smallest useful behavior.
5. Add unit tests and TestKit functional tests as applicable.
6. Verify configuration-cache compatibility and task input/output correctness.
7. Document usage and compatibility.
8. Publish independently where appropriate.

## Change lifecycle

`propose → design → tasks → validate → implement → test → update specifications → archive`

## Roadmap

| Phase | Focus                                                                                    | Expected outcome                             |
|-------|------------------------------------------------------------------------------------------|----------------------------------------------|
| 0     | Foundation: conventions, version catalog, build logic, test baseline, OpenSpec, CI gates | Reliable development environment             |
| 1     | Shared libraries, starting with `git-utils`; others as real consumers need them          | Stable reusable foundations                  |
| 2     | First focused plugins: `git-metadata` and small plugins on shared Git APIs               | Proven library-to-plugin-to-consumer pattern |
| 3     | Core utility/project: properties, metadata, file, JSON/YAML, environment, validation     | Reusable foundational capabilities           |
| 4     | Quality, testing and dependency integrations                                             | Consistent engineering practices             |
| 5     | Security, publishing, release and CI metadata                                            | Delivery automation                          |
| 6     | Composite conventions from validated plugins                                             | Convenient project adoption                  |
| 7     | Release hardening: compatibility matrix, docs, publishing, consumer verification         | First supported internal release             |

First implementation slice: `git-utils`, then `git-metadata`.

## Open decisions

- Supported Gradle and Java compatibility matrix for published releases.
- Internal Maven repository URL, credential mechanism and release permissions.
- Whether signing is mandatory for all releases, and the approved mechanism.
- Upstream plugin/library choices and version constraints for wrapper plugins.
- Whether all 56 plugin modules stay separate after implementation discovery.
- Detailed API contracts and edge-case behavior for each shared library.
- Release automation, changelog generation and deprecation policy.

## Git integration decision

Use Eclipse JGit behind the `git-utils` abstraction as the default Java integration. Do not make Grgit the foundation:
it was identified as archived/frozen and unsuitable as a configuration-cache-oriented foundation. Native Git CLI may
still be used for cases where it is the more suitable mechanism (for example, Git hooks).

Proposed public API direction:

- `GitProvider.openRepository(Path)`
- `GitRepository.getMetadata()`
- `GitRepository.getCurrentBranch()`
- `GitRepository.getLatestCommit()`
- `GitRepository.getCommits(int)`
- `GitRepository.getTags()`
- `GitRepository.hasUncommittedChanges()`

JGit-specific implementation details should remain internal, for example under `internal.jgit`.
