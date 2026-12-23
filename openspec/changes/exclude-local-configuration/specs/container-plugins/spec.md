# Spec Delta

## ADDED Requirements

### Requirement: No local configuration in Docker images

`docker-conventions` SHALL leave `application-local.yml`, `application-local.yaml` and `application-local.properties` out
of the JAR that it puts into the generated image, unless
the Gradle property `includeLocalConfiguration` is `true`.

#### Scenario: Generated Dockerfile

- **WHEN** `dockerBuild` runs with the generated Dockerfile
- **THEN** the JAR in the Docker context does not have the file.
