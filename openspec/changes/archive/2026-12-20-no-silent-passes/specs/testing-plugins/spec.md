# Spec Delta

## MODIFIED Requirements

### Requirement: Test coverage

The `test-coverage` plugin SHALL produce XML and HTML coverage reports and enforce a minimum only when one is
configured. With a minimum, code without tests SHALL count as uncovered.

#### Scenario: Coverage below minimum

- **WHEN** coverage is below the configured minimum
- **THEN** `check` fails.

#### Scenario: Code without tests

- **WHEN** a minimum is configured for a module that has executable code but no tests
- **THEN** `check` fails.
