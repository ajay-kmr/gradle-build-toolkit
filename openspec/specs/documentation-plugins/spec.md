# documentation-plugins Specification

## Purpose

Define README generation and API documentation capabilities.

## Requirements

### Requirement: README generation

The `readme-generator` plugin SHALL render a README from a template and project values into the build directory, and
change the project's own README only through an explicit task.

#### Scenario: Unknown placeholder

- **WHEN** the template contains an undefined placeholder
- **THEN** the task fails naming it.

### Requirement: API documentation

The `api-documentation` plugin SHALL configure Javadoc consistently and package it as a JAR.

#### Scenario: Reproducible Javadoc

- **WHEN** documentation is generated twice
- **THEN** it contains no generation timestamp.
