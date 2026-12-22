# ci-cd-plugins Specification

## Purpose

Define CI environment detection and the build, artifact, deployment and release metadata that delivery pipelines rely
on.

## Requirements

### Requirement: CI detection

The `ci-detection` plugin SHALL expose whether the build runs in CI, the provider, build number and branch, as lazy
values for GitHub Actions, GitLab CI, Jenkins, Azure Pipelines and a generic `CI` fallback.

#### Scenario: Local build

- **WHEN** no CI variables are set
- **THEN** the provider is reported as local and the build does not fail.

### Requirement: Shared build metadata

The `build-metadata` plugin SHALL write project, build, deployment and artifact metadata to separate JSON files through
separate tasks, none of them part of `build`. Project, build and deployment metadata SHALL contain the project's
coordinates and the shared attributes, which the build and deployment files can override.

#### Scenario: Shared attribute

- **WHEN** a consumer adds a shared attribute
- **THEN** it appears in the project, build and deployment files.

#### Scenario: Project metadata only

- **WHEN** only project metadata is requested
- **THEN** no archive is built.

### Requirement: Build information

The `build-metadata` plugin SHALL record Java and Gradle details of the build. The build time SHALL be omitted unless
the consumer opts in.

#### Scenario: Repeat with unchanged inputs

- **WHEN** the task runs twice without opting in to build time
- **THEN** the second run is up to date.

### Requirement: Artifact metadata

The `build-metadata` plugin SHALL record the name, size and SHA-256 of each archive the project builds.

#### Scenario: Verify a checksum

- **WHEN** a listed artifact is hashed independently
- **THEN** the hash equals the recorded SHA-256.

### Requirement: Deployment metadata

The `build-metadata` plugin SHALL record the target environment of a deployment, and MUST NOT deploy anything.

#### Scenario: Missing environment

- **WHEN** deployment metadata is requested without a target environment
- **THEN** the task fails naming the missing property.

### Requirement: Release automation

The `release-automation` plugin SHALL provide a read-only `releaseCheck` and a separate `createReleaseTag` task. Tagging
SHALL require explicit opt-in, and it MUST NOT push.

#### Scenario: Dirty working tree

- **WHEN** a release is checked with uncommitted changes
- **THEN** `releaseCheck` fails and no tag is created.
