# Design

## Context

Modules differ: some have no `publish` task, and the root project often has no tasks of its own.

## Goals / Non-Goals

**Goals:** one definition for the build; no task left out without notice because of a spelling mistake.

**Non-Goals:** publishing only after the tests of all modules; aliases across included builds.

## Decisions

- **Same rule as Gradle's command line.** A task runs in every project that has it, and one that no project has is an
  error. Skipping a whole project because one task is missing would silently leave out its other tasks.
- **The error comes when the alias runs**, so that one unusable alias does not block the rest of the build.
- **The alias of a project wins** over a shared one, since it is more specific. An existing task is still never
  replaced.
- **Relative paths are refused**, because they would mean something else in every project.

## Risks / Trade-offs

- With configuration on demand, not all projects are known → a task that is not found causes a warning instead.
