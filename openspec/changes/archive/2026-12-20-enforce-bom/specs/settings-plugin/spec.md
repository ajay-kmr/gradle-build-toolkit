# Spec Delta

## ADDED Requirements

### Requirement: One BOM per build

With a configured BOM, the `settings` plugin SHALL apply it and its check to every Java project of the build. Without
one, it MUST NOT add a dependency policy.

#### Scenario: Project that does not mention the BOM

- **WHEN** `bom` is set in `settings.gradle` and a Java project declares its own version for a module of the BOM
- **THEN** the `check` of that project fails.
