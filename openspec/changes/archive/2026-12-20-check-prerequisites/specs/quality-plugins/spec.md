# Spec Delta

## MODIFIED Requirements

### Requirement: License header

The `license-header` plugin SHALL check source files for a configured header in `check`, and change files only through
an explicit apply task. It SHALL fail in a project without a Java plugin.

#### Scenario: Missing header

- **WHEN** a source file lacks the header
- **THEN** `check` fails and the file is unchanged.

#### Scenario: No Java plugin

- **WHEN** a header is set in a project without a Java plugin
- **THEN** `check` fails and says that a Java plugin is needed.
