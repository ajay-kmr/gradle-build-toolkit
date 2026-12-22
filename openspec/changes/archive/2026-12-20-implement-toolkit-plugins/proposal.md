# Proposal

## Why

All 57 plugins and 11 shared libraries are placeholders: applying a plugin only logs a message. Consumers need working
capabilities, built in an order that proves the library-to-plugin-to-consumer pattern before it is repeated.

## What Changes

- Implement the 11 shared libraries behind toolkit-owned APIs.
- Implement the 52 focused plugins and 5 composite conventions with typed extensions, tasks, documentation and tests.
- Add TestKit functional tests, including configuration-cache reuse, to every plugin.
- Replace the placeholder `*Library` classes with real APIs.
- **BREAKING** (unreleased): replace `json-operations` and `yaml-operations` with one `data-operations` plugin.
- Add the composite `release-standard`, which combines publishing, signing, SBOM and provenance.
- Set the Java version of all modules in one place and lower it from 25 to 21.
- **BREAKING** (unreleased): replace `project-metadata`, `build-info`, `artifact-metadata` and `deployment-metadata`
  with one `build-metadata` plugin. With the changes above, the catalog has 54 plugins.
- **BREAKING** (scaffold only): `build-cache` becomes a settings plugin, because a project plugin cannot configure the
  build cache.
- Allow documented configuration-cache exceptions for on-demand tasks whose upstream plugins cannot support it.
- Publish container images with Jib, and build Dockerfile images with the Docker executable.

Out of scope: publishing the toolkit itself, the final namespace, CI pipeline setup, and Gradle versions other than
9.9.4.

## Capabilities

### New Capabilities

- `git-plugins`: Define what the five Git plugins expose to consumer builds: repository metadata, derived versions,
  changelogs, policy checks and hook installation.
- `ci-cd-plugins`: Define CI environment detection and the build, artifact, deployment and release metadata that
  delivery pipelines rely on.
- `project-plugins`: Define property handling, environment configuration and project reporting
  capabilities.
- `dependency-plugins`: Define dependency governance: policy, locking, updates, reports, vulnerability scanning and
  licence compliance.
- `testing-plugins`: Define test execution conventions, integration testing, reporting, coverage, retry and fixture
  capabilities.
- `quality-plugins`: Define source quality, static analysis, licence header and documentation checks.
- `build-plugins`: Define build cache, performance, reproducibility and compatibility capabilities for consumer builds.
- `security-plugins`: Define secret detection, SBOM generation, artifact signing and build provenance capabilities.
- `publishing-plugins`: Define publication of Maven, generic, container and Helm artifacts.
- `container-plugins`: Define container image build conventions and image security scanning.
- `documentation-plugins`: Define README generation and API documentation capabilities.
- `utility-plugins`: Define typed, reusable task types for file, archive, data and process operations.
- `convention-plugins`: Define the composite conventions that assemble focused plugins into supported project profiles.

### Modified Capabilities

- `implementation-standards`: adds rules for declared configuration-cache exceptions.
- `shared-libraries`: adds Git edge cases, parse errors, extraction limits and version ordering.

## Impact

- **Code:** every module in `libraries/` and `plugins/`, plus `build-logic` and `gradle/libs.versions.toml`.
- **New dependencies:** Versions, Dependency-Check, License Report, Test Retry, SpotBugs, Spotless, CycloneDX, Helm, Jib
  and Spring Boot Gradle plugins.
- **External executables, only when their tasks run:** Docker, Helm, Gitleaks, Trivy.
- **Documentation:** module READMEs, plugin and library catalogs, and the four examples.
