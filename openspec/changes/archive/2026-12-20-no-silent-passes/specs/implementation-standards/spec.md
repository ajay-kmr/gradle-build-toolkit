# Spec Delta

## ADDED Requirements

### Requirement: No silent passes

A plugin that checks something SHALL fail or warn when its configuration cannot take effect or there is unexpectedly
nothing to check, and a functional test SHALL cover this.

#### Scenario: Configured check has no effect

- **WHEN** a consumer configures a check in a way that can never match or run
- **THEN** the build fails or warns and says how to correct it.
