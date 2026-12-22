# Spec Delta

## MODIFIED Requirements

### Requirement: Java application convention

The `java-application` plugin SHALL compose Gradle's application plugin with `test-conventions`, `test-coverage`,
`code-quality`, `build-reproducibility` and `task-aliases`.

#### Scenario: Minimal application

- **WHEN** a consumer applies it and sets a main class
- **THEN** `build` compiles, tests, checks and packages the application.

#### Scenario: Maven habit

- **WHEN** a consumer defines the alias `install` for `build` and runs it
- **THEN** `build` runs.
