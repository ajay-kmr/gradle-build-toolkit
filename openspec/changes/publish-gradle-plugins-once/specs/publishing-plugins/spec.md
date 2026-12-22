# Spec Delta

## ADDED Requirements

### Requirement: Gradle plugin projects are published once

In a project with `java-gradle-plugin`, the `maven-publishing` plugin SHALL upload and sign each version of the project
once, together with the plugin markers, whichever of the two plugins is applied first.

#### Scenario: Publish a Gradle plugin

- **WHEN** a consumer publishes a project that declares a Gradle plugin
- **THEN** its JAR is uploaded once, and the marker of the plugin refers to it.

#### Scenario: Sign a Gradle plugin

- **WHEN** signing is enabled for such a project
- **THEN** publishing succeeds and every uploaded file has a valid signature.
