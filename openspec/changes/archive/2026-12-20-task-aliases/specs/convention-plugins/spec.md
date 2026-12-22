# Spec Delta

## MODIFIED Requirements

### Requirement: Java application convention

The `java-application` plugin SHALL compose Gradle's application plugin with `test-conventions`, `test-coverage`,
`code-quality`, `build-reproducibility` and `task-aliases`.

#### Scenario: Minimal application

- **WHEN** a consumer applies it and sets a main class
- **THEN** `build` compiles, tests, checks and packages the application.

#### Scenario: Maven habit

- **WHEN** a consumer runs `install`
- **THEN** `build` runs.

### Requirement: Java library convention

The `java-library` plugin SHALL compose Gradle's Java library plugin with `test-conventions`, `test-coverage`,
`code-quality`, `build-reproducibility`, `maven-publishing` and `task-aliases`.

#### Scenario: Publish locally

- **WHEN** a consumer runs `publishToMavenLocal`
- **THEN** the JAR, sources and POM are published.
