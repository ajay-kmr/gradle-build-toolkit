# Spec Delta

## ADDED Requirements

### Requirement: Docker images for applications only

If a project has the Spring Boot plugin and a disabled `bootJar`, or uses `spring-boot-library`, `docker-conventions`
SHALL skip building an image and log the reason, unless the project sets its own Dockerfile or JAR.

#### Scenario: Disabled bootJar

- **WHEN** `dockerBuild` runs in a Spring Boot project whose `bootJar` is disabled
- **THEN** the task is skipped, the reason is logged and the build succeeds.

#### Scenario: Own Dockerfile

- **WHEN** the same project sets its own Dockerfile
- **THEN** the image is built.
