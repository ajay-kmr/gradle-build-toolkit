# Design

## Context

Gradle copies resources to `build/resources/main`, which `bootRun`, tests, archives and Jib all read.

## Goals / Non-Goals

**Goals:** no local configuration in anything that is handed on; no change for running and testing.

**Non-Goals:** finding secrets in other files, which is the job of `secret-detection`; archives that a project does not
build itself.

## Decisions

- **Exclude from archives, not from `processResources`**, since `bootRun` and tests need the file.
- **On the root of the archive's contents.** `WEB-INF` of a WAR and `META-INF` do not inherit what the task excludes.
  `getRootSpec()` is public, but returns an internal type of Gradle.
- **A Jib extension for images**, because Jib reads the resources directory and not the JAR. It is added last, so it also
  filters what other extensions add.
- **Left out by default, included on request**, so that a production build is safe without anyone remembering a setting.
  The request is a Gradle property, which suits the command line of one developer better than a shared build script.
  With it, the build warns.

## Risks / Trade-offs

- `includeLocalConfiguration=true` in a `gradle.properties` also affects what is published → the build warns each time it
  is configured.
- A Dockerfile of the project's own can still copy the file → documented.
- Only these names are recognized, not other profiles → documented.
