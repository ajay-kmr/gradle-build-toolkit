# Change: Initial Gradle Build Toolkit Baseline

## Why

Establish an organization-wide reusable Gradle toolkit with a broad, discoverable module catalog and consistent
architecture before implementing individual capabilities. This reduces later structural refactoring and discourages
duplicate implementations across projects.

## Scope

- Establish the multi-project repository foundation.
- Establish Java 25 and Gradle 9.9.4 baselines.
- Establish centralized dependency version management.
- Scaffold 57 plugin modules in 13 categories.
- Scaffold 11 shared library modules.
- Define plugin ID conventions and module types.
- Define reuse-first, adapter/wrapper, and composite convention architecture.
- Define JUnit 5, TestKit, and configuration-cache-oriented implementation standards.
- Define testing, compatibility, publishing, security and OpenSpec governance requirements.
- Record known build scaffold corrections.

The baseline requirements were written directly into `openspec/specs/` when OpenSpec was introduced, so this change
carries no spec deltas (`skip_specs: true`). Later changes use deltas.

## Out of scope for this baseline

- Production implementation of all 57 plugins and 11 libraries.
- Final internal Maven repository URL, credentials, and publishing pipeline.
- Final API design for every module.
- Final selection/configuration of every upstream plugin dependency.
- Full compatibility matrix or support policy beyond the selected Java/Gradle baseline.
- Release automation and deprecation policy details.

## Expected outcome

A structurally complete repository with module placeholders, documented architecture/catalogs, and a clear incremental
implementation path. The scaffold builds in the working tree with configuration cache enabled; a fresh-clone build
remains acceptance work (see tasks).
