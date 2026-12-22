# convention-plugins Specification

## Purpose

Define the composite conventions that assemble focused plugins into supported project profiles.

## Requirements

### Requirement: Java application convention

The `java-application` plugin SHALL compose Gradle's application plugin with `test-conventions`, `test-coverage`,
`code-quality`, `build-reproducibility` and `task-aliases`.

#### Scenario: Minimal application

- **WHEN** a consumer applies it and sets a main class
- **THEN** `build` compiles, tests, checks and packages the application.

#### Scenario: Maven habit

- **WHEN** a consumer runs `install`
- **THEN** `build` runs.

### Requirement: Java library convention

The `java-library` plugin SHALL compose Gradle's Java library plugin with `test-conventions`, `test-coverage`,
`code-quality`, `build-reproducibility`, `maven-publishing` and `task-aliases`.

#### Scenario: Publish locally

- **WHEN** a consumer runs `publishToMavenLocal`
- **THEN** the JAR, sources and POM are published.

### Requirement: Spring Boot application convention

The `spring-boot-application` plugin SHALL compose `java-application` with the Spring Boot plugin and Boot-managed
dependency versions.

#### Scenario: Starter without a version

- **WHEN** a Boot starter is declared without a version
- **THEN** it resolves to the Boot-managed version.

### Requirement: Spring Boot library convention

The `spring-boot-library` plugin SHALL compose `java-library` with Boot-managed dependency versions and MUST NOT build
an executable archive.

#### Scenario: Build the library

- **WHEN** a consumer runs `build`
- **THEN** a plain JAR is produced and no boot JAR.

### Requirement: CI/CD standard convention

The `ci-cd-standard` plugin SHALL compose `git-metadata`, `ci-detection` and `build-metadata`.

#### Scenario: Build outside CI

- **WHEN** the convention is applied locally
- **THEN** the metadata tasks work without CI variables.

### Requirement: Release standard convention

The `release-standard` plugin SHALL compose `maven-publishing`, `artifact-signing`, `sbom-generation` and
`build-provenance`, and publish the SBOM and provenance with the project's other artifacts. Signing SHALL remain opt-in.

#### Scenario: Publish a release

- **WHEN** a consumer publishes a Java project
- **THEN** the SBOM and provenance are published next to the JAR.

#### Scenario: Signing enabled

- **WHEN** the consumer enables signing
- **THEN** every published file has a valid signature, including the SBOM and provenance.

#### Scenario: Prepare without publishing

- **WHEN** `prepareRelease` runs
- **THEN** the project is tested, the SBOM and provenance are generated, and nothing is published.
