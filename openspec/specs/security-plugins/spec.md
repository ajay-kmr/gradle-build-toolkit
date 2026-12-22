# security-plugins Specification

## Purpose

Define secret detection, SBOM generation, artifact signing and build provenance capabilities.

## Requirements

### Requirement: Secret detection

The `secret-detection` plugin SHALL run the Gitleaks executable through an explicit task and write a redacted report.

#### Scenario: Executable missing

- **WHEN** Gitleaks is not installed
- **THEN** the task fails naming the executable and how to configure its path.

### Requirement: SBOM generation

The `sbom-generation` plugin SHALL generate a CycloneDX SBOM of runtime dependencies.

#### Scenario: Runtime dependency

- **WHEN** the project has a runtime dependency
- **THEN** the SBOM lists it with its version.

### Requirement: Artifact signing

The `artifact-signing` plugin SHALL sign publications only when the consumer opts in, with keys supplied through the
environment or Gradle properties. Enabling it in a project without a publishing plugin SHALL be an error.

#### Scenario: Opted in without a key

- **WHEN** signing is enabled and no key is available
- **THEN** the build fails naming the expected properties.

#### Scenario: Nothing to sign

- **WHEN** signing is enabled in a project without a publishing plugin
- **THEN** the build fails and names the plugin to apply.

### Requirement: Build provenance

The `build-provenance` plugin SHALL write an in-toto statement with a SLSA provenance predicate listing artifact
digests, source and builder. It MUST state that the document is unsigned.

#### Scenario: Source unknown

- **WHEN** the project is not in a Git repository
- **THEN** the source is omitted and not invented.
