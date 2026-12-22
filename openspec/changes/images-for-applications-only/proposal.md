# Proposal

## Why

Not every Spring Boot module is an application. With `bootJar` disabled, `docker-conventions` fails with an unclear
error, and
`container-publishing` still builds and pushes an image. For a `spring-boot-library`, both create images nobody wants.

## What Changes

- Both plugins skip their image tasks, and say so, if the Spring Boot plugin is applied and `bootJar` is disabled, or if
  the
  project uses the `spring-boot-library` convention.
- `dockerBuild` still runs with a Dockerfile or JAR that the project sets itself.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `container-plugins`: `docker-conventions` builds no image for a Spring Boot project that is not an application.
- `publishing-plugins`: `container-publishing` pushes no image for such a project.

## Impact

A project that disabled `bootJar` but published an image with Jib has to enable `bootJar` again. Nothing is released
yet.
