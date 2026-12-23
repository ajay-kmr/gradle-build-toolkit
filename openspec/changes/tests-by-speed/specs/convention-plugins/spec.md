# Spec Delta

## ADDED Requirements

### Requirement: Tests by speed

The `spring-boot-service-library` and `spring-boot-service-application` plugins SHALL add the tasks `fastTest`,
`mediumTest`, `slowTest` and `verySlowTest`, which run the test classes without a speed tag and those with the JUnit tag
`medium`, `slow` and `very-slow`. The `test` task SHALL still run all of them.

#### Scenario: Tagged class

- **WHEN** a test class has the tag `slow` and `slowTest` runs
- **THEN** the class runs, and it does not run in the other three tasks.

#### Scenario: Several tags

- **WHEN** a test class has one speed tag and inherits another
- **THEN** it runs only in the task of the slowest of them.

#### Scenario: No matching test

- **WHEN** no test class has the tag of a task
- **THEN** the task passes.
