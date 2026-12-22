# Spec Delta

## ADDED Requirements

### Requirement: Parallel test execution

The `test-conventions` plugin SHALL run the test classes of each test task in parallel processes, by default half of
the processors and at least one. It SHALL offer JUnit Jupiter's parallel execution on threads, off by default. Both
settings SHALL have a Gradle property as default, and a value in the build script SHALL win.

#### Scenario: Default

- **WHEN** it is applied without further configuration
- **THEN** each test task may use as many processes as half of the processors, and no JUnit parallel setting is set.

#### Scenario: Gradle property

- **WHEN** a build runs with `-PtestMaxParallelForks=1`
- **THEN** each test task uses one process.

#### Scenario: Build script and Gradle property

- **WHEN** the build script and a Gradle property set different values
- **THEN** the value of the build script is used.

#### Scenario: Unknown value

- **WHEN** `junitParallel` is not `none`, `classes` or `all`
- **THEN** the build fails and names the allowed values.
