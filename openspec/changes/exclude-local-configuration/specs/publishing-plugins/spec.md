# Spec Delta

## ADDED Requirements

### Requirement: No local configuration in publications and images

`maven-publishing` SHALL leave `application-local.yml`, `application-local.yaml` and `application-local.properties` out of
every archive of the project, and `container-publishing` SHALL leave them out of the image, unless
the Gradle property `includeLocalConfiguration` is `true`.

#### Scenario: Image from the resources directory

- **WHEN** Jib builds an image of a project with `src/main/resources/application-local.yml`
- **THEN** no layer of the image has the file.
