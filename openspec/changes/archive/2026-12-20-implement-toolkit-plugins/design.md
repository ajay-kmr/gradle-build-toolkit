# Design

## Context

See `proposal.md` for motivation. Every module compiles and has one `ProjectBuilder` test, but no module depends on a
library or an upstream plugin, and each repeats the same build script.

Each candidate upstream plugin was run twice or more in a throwaway Java project with Gradle 9.9.4, JDK 25 and
configuration cache enabled (2026-12-20):

| Upstream                                      | Version                | Result                                                                                                                                          |
|-----------------------------------------------|------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------|
| Checkstyle, PMD, JaCoCo (Gradle core plugins) | 14.5.0, 7.30.0, 0.8.16 | Cache reused                                                                                                                                    |
| Test Retry                                    | 1.6.6                  | Cache reused                                                                                                                                    |
| SpotBugs                                      | 6.5.15                 | Cache reused                                                                                                                                    |
| CycloneDX                                     | 3.6.1                  | Cache reused                                                                                                                                    |
| Spotless                                      | 8.12.0                 | Cache reused from the third run                                                                                                                 |
| Spring Boot                                   | 4.2.1                  | Cache reused from the third run                                                                                                                 |
| Versions                                      | 0.54.0                 | Works; cache entry discarded                                                                                                                    |
| License Report                                | 3.1.6                  | Works; cache entry discarded                                                                                                                    |
| OWASP Dependency-Check                        | 13.1.0                 | Uses `Task.project` at execution, so the entry is discarded. The scan itself was not verified: it ran with database updates disabled and failed |
| Jib                                           | 3.5.6                  | Build fails with the cache enabled, unless its tasks are declared incompatible; then it works and the entry is discarded                        |

## Goals / Non-Goals

**Goals:** one repeatable module pattern; real behavior behind every catalog entry; every default-lifecycle task reuses
the configuration cache.

**Non-Goals:** abstractions over several tools per capability; supporting other Gradle or JDK versions; installing
external executables.

## Decisions

### 1. One module pattern

Each plugin has a typed extension, typed tasks, and a plugin class that only registers and wires them. Logic that does
not need Gradle goes to a library, where plain unit tests cover it. Alternative: logic in task classes, which is slower
to test and cannot be reused.

### 2. Shared build conventions

`build-logic` gets `toolkit.library` and `toolkit.plugin` conventions for the toolchain, JUnit, TestKit and JARs,
replacing 68 copies of the same block. Each module keeps its ID, description and dependencies. Alternative: keep the
copies, which makes every later change a 68-file edit.

### 3. Compose by plugin class, not ID

Composites and cross-plugin reactions apply toolkit plugins by class. IDs follow `toolkitGroup`, so ID strings in Java
would break when the namespace changes. The "Applied ..." log lines are removed for the same reason.

### 4. Upstream plugins are implementation dependencies

Wrapper modules depend on the upstream artifact, pinned in the version catalog. Consumers therefore need no upstream
version, but must be able to resolve it.

### 5. Accept declared configuration-cache exceptions

`dependency-updates`, `license-compliance`, `dependency-security` and `container-publishing` wrap plugins that cannot
support the cache. Their tasks are declared incompatible and kept out of `check` and `build`. Alternative: reimplement
them, which contradicts reuse-first and would mean maintaining vulnerability matching and a registry client.

### 6. Jib for publishing, Docker for Dockerfile builds

`container-publishing` pushes with Jib, which needs no Docker daemon. Undeclared, Jib fails under the configuration
cache; a test confirmed that it works once its tasks are declared incompatible. `docker-conventions` runs the Docker
executable, for projects that need a Dockerfile.

### 6a. Process execution belongs to `process-utils`

Executables run through `process-utils` from task actions, not through `ExecOperations`, because every call needs an
argument list, a timeout, termination of child processes and captured output in one place.

### 7. `build-cache` is a settings plugin

Build cache configuration belongs to `Settings`. The plugin ID stays the same but is applied in `settings.gradle`.

### 8. Git and environment access

Git state is read through a `ValueSource` backed by `git-utils` (JGit), so the configuration cache tracks it. Only
`git-hooks` and `release-automation` write to a repository, and only from explicit tasks. Environment variables are read
through Gradle providers. Applying a plugin reads neither.

### 9. Testing external tools

Docker, Helm, Gitleaks and Trivy tasks are tested with stub executables that record their arguments and return chosen
exit codes, which keeps tests hermetic. Only Docker is installed on the current development machine, so real Helm,
Gitleaks and Trivy runs stay unverified until those tools are available, and module status must say so.

### 10. Lifecycle status

A module moves to `implemented` when its tests and README are complete. None moves to `validated` or `released` in this
change: that needs a compatibility matrix and a consumer resolving published artifacts.

### 11. Upstream candidates for custom plugins

Each candidate was run at least three times in a throwaway project with Gradle 9.9.4, JDK 25 and configuration cache
enabled (2026-12-20). Only the Helm fork was adopted: with real Helm 4.3.3 it bundled chart dependencies and showed
template errors, and the toolkit's own implementation did neither. The wrapper keeps the toolkit's extension, takes the
chart's name and version from `Chart.yaml`, and adds the OCI push that upstream lacks.

| Candidate                       | For                                    | Result                                                                                                                                                                                  |
|---------------------------------|----------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| gradle-git-properties 4.0.2     | `git-metadata`                         | Cache reused; follows new commits. By default it records the builder's name, email and host name, and reports a detached HEAD as branch `HEAD`, which the `git-metadata` spec rules out |
| axion-release 1.21.5            | `git-versioning`, `release-automation` | Cache reused; correct after commits, detached HEAD and in a worktree. Commits after a tag share one `-SNAPSHOT` version. Release tasks were not run                                     |
| docker-remote-api 10.0.0        | `docker-conventions`                   | Cache reused; built a real image                                                                                                                                                        |
| build-extensions-oss helm 3.3.1 | `helm-publishing`                      | **Adopted.** Cache reused from the third run                                                                                                                                            |
| unbroken-dome helm 2.0.0        | `helm-publishing`                      | Fails with the configuration cache; last released in 2023                                                                                                                               |

### 12. One plugin for build metadata

`project-metadata`, `build-info`, `artifact-metadata` and `deployment-metadata` became `build-metadata`, which leaves 54
plugins. Three of them wrote the same coordinates and attributes, so they share the abstract `MetadataTask`. Artifact
metadata has neither and stays separate within the plugin. The base class lives in the plugin, because libraries must
stay free of Gradle types. Alternative: four plugins on a common class, which tidies the toolkit but leaves consumers
with four plugins to apply and the same attributes to repeat.

### 13. One Java version setting

`toolkitJavaVersion` in `gradle.properties` sets the toolchain that compiles and tests every module, and TestKit runs
consumer builds on the same Java. It is 21, the lowest that Checkstyle 14 allows, and can be 25 by changing that one
value. Alternative: compile with a newer JDK and `--release 21`, which would leave the tests running on a Java that
consumers may not have.

### 14. One plugin for JSON and YAML

`data-operations` replaces `json-operations` and `yaml-operations`, whose tasks differed only in the parser. The file
extension selects the format, which also allows merging and converting between the two.

## Risks / Trade-offs

- [Upstream plugins conflict on one consumer classpath] → a test applies each composite with its full classpath.
- [Java 21 bytecode excludes consumers running Gradle on an older JDK] → 21 is the lowest version that Checkstyle 14
  allows; documented on the compatibility page.
- [TestKit makes `build` much slower across 57 modules] → keep logic in unit-tested libraries, and use a few functional
  tests per plugin.
- [The Dependency-Check database download is slow and needs network] → never in `check`; tests verify configuration
  only.
- [Remaining catalog overlap] → consolidation stays an open decision in `project.md`.

## Migration Plan

Groups land in order, and each leaves `./gradlew build` passing. Nothing is published, so rollback is reverting a group.
