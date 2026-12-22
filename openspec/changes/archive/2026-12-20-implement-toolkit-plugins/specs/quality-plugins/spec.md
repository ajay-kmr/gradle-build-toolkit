# Spec Delta

## Purpose

Define source quality, static analysis, licence header and documentation checks.

## ADDED Requirements

### Requirement: Code quality

The `code-quality` plugin SHALL run Checkstyle and PMD in `check` with bundled, overridable rules.

#### Scenario: Override the rules

- **WHEN** a consumer sets its own Checkstyle file
- **THEN** that file is used instead of the bundled rules.

### Requirement: Static analysis

The `static-analysis` plugin SHALL run SpotBugs in `check` with configurable effort and report level.

#### Scenario: Bug found

- **WHEN** SpotBugs reports a bug at or above the report level
- **THEN** `check` fails and links the report.

### Requirement: License header

The `license-header` plugin SHALL check source files for a configured header in `check`, and change files only through
an explicit apply task.

#### Scenario: Missing header

- **WHEN** a source file lacks the header
- **THEN** `check` fails and the file is unchanged.

### Requirement: Documentation check

The `documentation-check` plugin SHALL verify that configured documents exist and that their relative links resolve.

#### Scenario: Broken link

- **WHEN** a document links to a missing local file
- **THEN** the failure names the document, line and target.
