# Tasks: Initial Gradle Build Toolkit Baseline

## Completed / scaffolded

- [x] Agree on project name `gradle-build-toolkit`.
- [x] Agree on organization-wide reusable Gradle plugin/library purpose.
- [x] Agree on reuse-first adapter, wrapper, custom utility, and composite convention architecture.
- [x] Agree on Java 25 toolchain baseline.
- [x] Set Gradle wrapper target to 9.9.4.
- [x] Agree on Groovy DSL build scripts.
- [x] Agree on a common initial toolkit version.
- [x] Define plugin ID convention `dev.gradle.toolkit.<module-name>`.
- [x] Define 13 plugin categories and 57 plugin modules.
- [x] Define 11 shared library modules.
- [x] Generate the initial repository scaffold (reported as 292 files).
- [x] Add initial documentation/catalog files.
- [x] Add placeholder plugin implementations and tests.
- [x] Add placeholder shared library classes and tests.
- [x] Identify and document duplicate version-catalog import issue and its correction.
- [x] Identify JUnit Platform launcher runtime issue and propose central dependency fix.
- [x] Identify configuration-cache issue in `printModuleInventory` and propose capture-at-configuration fix.
- [x] Reconcile the OpenSpec baseline with `gradle-build-toolkit-requirements.md`.
- [x] Confirm the JUnit Platform launcher fix: module tests execute under `./gradlew build`.
- [x] Confirm `printModuleInventory` works and configuration cache is reused on the second invocation.
- [x] Run `./gradlew build` successfully in the working tree (2026-12-20).
- [x] Verify all 57 plugin IDs are unique, follow the naming convention, and reference an existing implementation class.
- [x] Stop `.gitignore` from excluding the `plugins/build/` source directory.

## Pending implementation and verification

- [x] Commit the four `plugins/build/*` modules, now that `.gitignore` no longer excludes them.
- [x] Verify that a fresh clone builds with `./gradlew build`.
- [x] Move the hardcoded JUnit launcher version (`build.gradle`) and JUnit version (`build-logic/build.gradle`) to the
  version catalog.
- [ ] Record purpose, module type, owner and lifecycle status for every catalog module.
- [x] Finalize the namespace before any publication: `dev.gradle.toolkit` (decided 2026-12-20).
- [ ] Define CI gates: tests, configuration-cache reuse, formatting, static analysis and documentation checks.
- [x] Define and implement the public API of each shared library.
- [x] Implement `git-utils` with JGit behind toolkit-owned interfaces, in its own change that specifies the Git edge
  cases.
- [x] Implement `git-metadata` on top of `git-utils` as the first focused plugin.
- [x] Add meaningful unit tests for each library.
- [x] Add TestKit functional tests for each plugin.
- [x] Add configuration-cache tests for custom task/plugin workflows.
- [x] Add declared task inputs/outputs and lazy properties wherever applicable.
- [x] Select upstream plugins/libraries per capability and document rationale.
- [x] Implement modules incrementally without duplicating existing capabilities.
- [ ] Define internal Maven repository publishing configuration and credentials handling.
- [x] Verify independent plugin/library publication and consumption.
- [ ] Decide whether release signing is mandatory and which mechanism is approved.
- [ ] Define the deprecation policy and changelog approach.
- [ ] Add supported Gradle/JDK compatibility matrix and CI validation.
- [ ] Add release/versioning automation after baseline modules are stable.
