# Spec Delta

## ADDED Requirements

### Requirement: No local configuration in archives

The Java and Spring Boot conventions SHALL leave `application-local.yml`, `application-local.yaml` and
`application-local.properties` out of every archive of the project, in whatever directory they are, and SHALL keep them
available for running and testing it. If the Gradle property `includeLocalConfiguration` is `true`, they SHALL pack the
files and warn.

#### Scenario: Package an application

- **WHEN** `bootJar` or `bootWar` runs in a project with `src/main/resources/application-local.yml`
- **THEN** the archive has the other resources, but not this file.

#### Scenario: Run with the local profile

- **WHEN** `bootRun` runs with the profile `local`
- **THEN** the application uses the file.

#### Scenario: Package for the own machine

- **WHEN** `bootJar` runs with `-PincludeLocalConfiguration=true`
- **THEN** the JAR has the file and the build warns not to share it.
