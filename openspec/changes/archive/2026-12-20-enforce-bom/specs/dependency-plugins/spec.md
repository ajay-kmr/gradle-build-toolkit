# Spec Delta

## ADDED Requirements

### Requirement: BOM enforcement

With a configured BOM, the `dependency-policy` plugin SHALL add it to every source set and fail its check when the BOM
is not followed. Exceptions SHALL need a reason. Published libraries MUST stay usable by consumers.

#### Scenario: Own version

- **WHEN** a project declares a version for a module of the BOM
- **THEN** the check fails naming the module and the version of the BOM.

#### Scenario: Version raised by another library

- **WHEN** a transitive dependency changes a version that the BOM or an imported BOM sets
- **THEN** the check fails naming the library that requires it.

#### Scenario: Dependency that is not listed

- **WHEN** a direct dependency is not in the BOM
- **THEN** the check warns, or fails if `failOnUnmanaged` is set.

#### Scenario: Exception without a reason

- **WHEN** an exception has a blank reason
- **THEN** the check fails.

#### Scenario: Library with another BOM version

- **WHEN** a library brings along a newer version of the BOM
- **THEN** the check fails naming that version and the library.
