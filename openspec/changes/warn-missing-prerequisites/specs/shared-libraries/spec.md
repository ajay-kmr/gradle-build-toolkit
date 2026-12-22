# Spec Delta

## ADDED Requirements

### Requirement: Plugin support library

Code that several plugins share and that needs the Gradle API SHALL be in the `plugin-support` library. It MUST use only
public Gradle API and MUST NOT bring a Gradle version along as a dependency. General-purpose libraries MUST NOT depend
on it.

#### Scenario: Published library

- **WHEN** a plugin that uses `plugin-support` is resolved from a repository
- **THEN** no Gradle API artifact is resolved with it.
