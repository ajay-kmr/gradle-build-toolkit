# Design

## Context

`withPlugin` makes plugins independent of their order, but its action never runs if the other plugin is missing.

## Goals / Non-Goals

**Goals:** say which plugin has no effect, in which project and why.

**Non-Goals:** applying the Java plugin automatically; failing the build.

## Decisions

- **A warning, not an error.** Many builds apply such plugins to all modules, including a root project without code.
- **Decide late**, after other plugins have finished their own `afterEvaluate` work, to avoid false warnings.
- **`test-retry` looks for test tasks**, since other plugins than the Java ones add them too.
- **The helper has its own library**, because general-purpose libraries must not expose `Project`. It gets Gradle's API
  with `compileOnly`, so the published library brings no Gradle version along.

## Risks / Trade-offs

- Gradle does not repeat the warning when it reuses the configuration cache → accepted, as for `dependency-locking`.
