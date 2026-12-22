# Spec Delta

## MODIFIED Requirements

### Requirement: Environment configuration

The `environment-config` plugin SHALL merge a base configuration file with one for the selected environment, from
properties or YAML, with the environment file taking precedence. Ambiguous boolean words in YAML SHALL be errors unless
allowed.

#### Scenario: Unknown environment

- **WHEN** the selected environment has no file
- **THEN** the task fails naming the expected file.

#### Scenario: Ambiguous boolean word

- **WHEN** an unquoted `yes`, `no`, `on` or `off` is a YAML value and is not explicitly allowed
- **THEN** the task fails naming the file, line and column of each one.
