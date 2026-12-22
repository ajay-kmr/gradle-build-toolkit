# utility-plugins Specification

## Purpose

Define typed, reusable task types for file, archive, data and process operations.

## Requirements

### Requirement: File operations

The `file-operations` plugin SHALL provide typed copy, token replacement and checksum tasks whose outputs stay inside a
declared directory.

#### Scenario: Path escapes the output

- **WHEN** a destination resolves outside the declared directory
- **THEN** the task fails before writing.

### Requirement: Archive operations

The `archive-operations` plugin SHALL provide typed tasks to create and extract ZIP and TAR.GZ archives.

#### Scenario: Zip-slip entry

- **WHEN** an archive entry points outside the destination
- **THEN** extraction fails and nothing is written outside it.

### Requirement: Data operations

The `data-operations` plugin SHALL provide typed tasks to validate, merge and convert JSON and YAML files, choosing the
format by file extension. Ambiguous boolean words in YAML SHALL be errors unless allowed.

#### Scenario: Malformed file

- **WHEN** a JSON or YAML file is malformed
- **THEN** the failure names the file, line and column.

#### Scenario: Merge precedence across formats

- **WHEN** a JSON and a YAML file define the same key
- **THEN** the later file wins.

#### Scenario: Unknown extension

- **WHEN** a file has an extension other than `.json`, `.yaml` or `.yml`
- **THEN** the task fails naming the file and the supported extensions.

#### Scenario: Ambiguous boolean word

- **WHEN** an unquoted `yes`, `no`, `on` or `off` is a YAML value and is not explicitly allowed
- **THEN** the task fails naming the file, line and column of each one.

### Requirement: Process execution

The `process-execution` plugin SHALL provide a typed task running an executable with an argument list, timeout and
allowed exit codes.

#### Scenario: Timeout

- **WHEN** the process exceeds its timeout
- **THEN** it is terminated and the task fails stating the timeout.
