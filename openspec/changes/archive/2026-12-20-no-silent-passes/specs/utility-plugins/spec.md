# Spec Delta

## MODIFIED Requirements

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
