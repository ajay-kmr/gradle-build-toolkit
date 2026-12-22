# Spec Delta

## Purpose

Define property handling, environment configuration and project reporting capabilities.

## ADDED Requirements

### Requirement: Properties extraction

The `properties-extractor` plugin SHALL write properties selected by include and exclude patterns from configured files
to properties or JSON output.

#### Scenario: Sensitive key

- **WHEN** a selected key matches a sensitive-name pattern
- **THEN** its value is masked in the output.

### Requirement: Properties validation

The `properties-validator` plugin SHALL check configured files for required keys and value patterns and report every
violation in one run.

#### Scenario: Several violations

- **WHEN** a file has two missing keys
- **THEN** the failure lists both keys and the file.

### Requirement: Environment configuration

The `environment-config` plugin SHALL merge a base configuration file with one for the selected environment, from
properties or YAML, with the environment file taking precedence.

#### Scenario: Unknown environment

- **WHEN** the selected environment has no file
- **THEN** the task fails naming the expected file.

### Requirement: Project report

The `project-report` plugin SHALL write a Markdown report of the project's coordinates, applied plugins, modules and
declared dependencies, without resolving configurations.

#### Scenario: Offline report

- **WHEN** the report runs offline with an empty dependency cache
- **THEN** it succeeds.
