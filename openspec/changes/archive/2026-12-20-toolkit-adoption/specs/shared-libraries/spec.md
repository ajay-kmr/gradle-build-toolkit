# Spec Delta

## ADDED Requirements

### Requirement: YAML values

`yaml-utils` SHALL read values by YAML 1.2, where only `true` and `false` are booleans, and SHALL quote text on writing
that would otherwise be read as another type. A list at the top level SHALL be one document.

#### Scenario: Unquoted yes and no

- **WHEN** a document contains an unquoted `yes` or `no`
- **THEN** the value is text.

#### Scenario: Text that looks like a number

- **WHEN** the text `0x1F` is written and read again
- **THEN** it is still text.
