# testing-plugins Specification

## Purpose

Define test execution conventions, integration testing, reporting, coverage, retry and fixture capabilities.

## Requirements

### Requirement: Test conventions

The `test-conventions` plugin SHALL configure Java test tasks for JUnit Platform with the launcher available, and
consistent logging.

#### Scenario: Plain Java project

- **WHEN** it is applied to a project with a JUnit 5 test
- **THEN** the test runs without further configuration.

### Requirement: Integration tests

The `integration-test` plugin SHALL add an `integrationTest` source set and task that run after unit tests and as part
of `check`.

#### Scenario: Run unit tests only

- **WHEN** a consumer runs `test`
- **THEN** integration tests are not executed.

### Requirement: Test reporting

The `test-reporting` plugin SHALL write a machine-readable summary of test results, including when tests fail.

#### Scenario: Failing test

- **WHEN** a test fails
- **THEN** the summary is still written and counts the failure.

### Requirement: Test coverage

The `test-coverage` plugin SHALL produce XML and HTML coverage reports and enforce a minimum only when one is
configured. With a minimum, code without tests SHALL count as uncovered.

#### Scenario: Coverage below minimum

- **WHEN** coverage is below the configured minimum
- **THEN** `check` fails.

#### Scenario: Code without tests

- **WHEN** a minimum is configured for a module that has executable code but no tests
- **THEN** `check` fails.

### Requirement: Test retry

The `test-retry` plugin SHALL retry failed tests a configurable number of times, by default only in CI.

#### Scenario: Local failure

- **WHEN** a test fails locally with default settings
- **THEN** it is not retried.

### Requirement: Test fixtures

The `test-fixtures` plugin SHALL enable Java test fixtures and exclude them from publication by default.

#### Scenario: Publish a library with fixtures

- **WHEN** a project with fixtures is published
- **THEN** the fixture variants are not published.
