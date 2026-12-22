# Design

## Context

Whether `bootJar` is enabled is known only after the build script ran, long after plugins are applied.

## Goals / Non-Goals

**Goals:** `./gradlew publishContainer` in a multi-module build publishes the applications only.

**Non-Goals:** changes for projects without Spring Boot; Spring Boot's own `bootBuildImage`.

## Decisions

- **Skip tasks instead of not applying the plugins**, since the decision is not known in time. The tasks stay visible.
- **Skip instead of fail**, so that one command works for all modules. Each skipped image task logs the reason.
- **`spring-boot-library` declares that it has no image**, because it does not apply the Spring Boot plugin. It does so
  with
  an extra property, which also works if the plugins come from different class loaders.
- **What a project sets itself wins**: a Dockerfile or JAR in `dockerConventions` shows that an image is wanted.

## Risks / Trade-offs

- Jib does not need `bootJar`, so a project may have disabled it only to save time → documented, and the message names
  it.
- A `bootJar` skipped by its own `onlyIf` condition is not recognized.
