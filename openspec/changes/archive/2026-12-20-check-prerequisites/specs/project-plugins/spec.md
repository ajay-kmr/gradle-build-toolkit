# Spec Delta

## MODIFIED Requirements

### Requirement: Properties validation

The `properties-validator` plugin SHALL check configured files for required keys and value patterns and report every
violation in one run. Rules without any file to check SHALL be an error.

#### Scenario: Several violations

- **WHEN** a file has two missing keys
- **THEN** the failure lists both keys and the file.

#### Scenario: No files

- **WHEN** rules are configured and no file is
- **THEN** the check fails naming the property to set.
