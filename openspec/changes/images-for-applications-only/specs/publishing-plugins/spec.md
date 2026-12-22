# Spec Delta

## ADDED Requirements

### Requirement: Published images for applications only

If a project has the Spring Boot plugin and a disabled `bootJar`, or uses `spring-boot-library`, `container-publishing`
SHALL skip all tasks that build or push an image and log the reason.

#### Scenario: Application and library in one build

- **WHEN** `publishContainer` runs in a build with a Spring Boot application and a module whose `bootJar` is disabled
- **THEN** only the image of the application is pushed.
