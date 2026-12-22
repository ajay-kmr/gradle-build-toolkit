# Design: Initial Gradle Build Toolkit Baseline

## Repository organization

Top-level areas established in the scaffold:

- `build-logic/` — included build for shared build logic/conventions.
- `docs/` — architecture, catalogs, development, testing, publishing, versioning, and migration guidance.
- `examples/` — usage example placeholders.
- `gradle/` — wrapper configuration and version catalog.
- `libraries/` — 11 shared Java library modules.
- `plugins/` — 57 plugin modules grouped into 13 categories.

The scaffold also includes root Gradle settings/build files and standard repository files (README, changelog, license,
contributing guide, and gitignore).

## Plugin module model

Each plugin module is intended to declare its own plugin ID and implementation class using `java-gradle-plugin`. Modules
should remain separately usable, with higher-level convention plugins composing lower-level capabilities.

## Shared library model

Shared libraries are Java library modules. They host common logic and adapters so plugin implementations do not
duplicate utility code or bind public APIs to third-party implementation details.

## Git choice

Eclipse JGit is the selected library behind the `git-utils` abstraction. Grgit was not selected as the foundation
because it was identified as archived/frozen and unsuitable for the desired configuration-cache-oriented architecture.
Git CLI remains an option for cases such as hook installation where it is more appropriate.

## Dependency management

Use the Gradle version catalog at `gradle/libs.versions.toml`. Gradle automatically creates the `libs` catalog from this
conventional file; do not import it again explicitly in settings.

Initial declared dependency versions include:

- JUnit: 5.11.4
- JGit: 7.1.0.202411261347-r
- Jackson: 2.18.2
- Commons Compress: 1.27.1

The JUnit Platform launcher runtime dependency should be aligned at 1.11.4.

## Build and cache design

- Use Java 25 toolchains.
- Use Gradle wrapper 9.9.4.
- Use lazy Provider APIs and typed task properties.
- Keep filesystem/network/process work out of plugin application/configuration.
- Ensure task actions do not capture Gradle script objects or query project models at execution time.
- The module inventory task captures a sorted list of project paths during configuration and prints only those strings
  during execution.

## Scaffold issues found

- **Duplicate version-catalog import** (resolved): an explicit `from(files("gradle/libs.versions.toml"))` failed with
  `Multiple 'from' invocations in version catalog`; it was removed.
- **Missing JUnit Platform launcher** (resolved): tests failed with `Failed to load JUnit Platform`; the root build now
  adds the launcher to `testRuntimeOnly` for Java subprojects.
- **Configuration-cache failure in `printModuleInventory`** (resolved): the task read `allprojects` in `doLast`; module
  paths are now captured during configuration, and cache reuse is confirmed.
- **Ignored `plugins/build/` category** (fixed in `.gitignore`, modules still to be committed): the `**/build/` rule
  also matched this source directory, so its four modules were never in version control. Exceptions for
  `/plugins/build/` and for the `build` Java package inside its modules now re-include them. Confirmed on 2026-12-20: a
  fresh clone without them fails with `Configuring project with invalid directory`.

## Testing and publishing

- JUnit 5 for unit tests.
- Gradle TestKit for plugin functional tests.
- Independently publish plugin modules where appropriate.
- Start with one common toolkit version.
- Configure internal Maven repository publishing in a later implementation step after repository endpoint and
  credentials strategy are known.
