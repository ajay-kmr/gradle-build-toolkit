# Proposal

## Why

`test-conventions` runs the test classes of a task one after another, although `maxParallelForks` exists. Consumers
with many tests wait longer than necessary, and each has to find and set the property.

## What Changes

- `maxParallelForks` defaults to half of the processors instead of `1`.
- New property `junitParallel` (`none`, `classes`, `all`; default `none`) turns on JUnit Jupiter's parallel execution
  on threads inside each test process.
- The Gradle properties `testMaxParallelForks` and `testJunitParallel` set the defaults. A value in the
  `testConventions` block wins.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `testing-plugins`: `test-conventions` runs tests in parallel and exposes the settings.

## Impact

Every project with `test-conventions`, also through `java-library`, `java-application` and the Spring Boot
conventions, runs each `Test` task in several processes. Tests that share a fixed port, a file or a database can fail;
`testMaxParallelForks=1` restores the old behaviour. Nothing is released yet.
