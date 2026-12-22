# container-plugins Specification

## Purpose

Define container image build conventions and image security scanning.

## Requirements

### Requirement: Docker conventions

The `docker-conventions` plugin SHALL build an image with the Docker executable from a configured Dockerfile or a
bundled non-root Java template, with standard OCI labels.

#### Scenario: Default template

- **WHEN** no Dockerfile is configured
- **THEN** the generated Dockerfile runs the application as a non-root user.

### Requirement: Container security

The `container-security` plugin SHALL scan an image with the Trivy executable and fail at a configurable severity.

#### Scenario: Finding above the threshold

- **WHEN** the scan reports a finding at the configured severity
- **THEN** the task fails and the report is kept.
