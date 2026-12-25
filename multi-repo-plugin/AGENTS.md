# Repository agent instructions

## OpenSpec workflow

This project uses OpenSpec for requirements and change tracking.

- Read `openspec/specs/` before changing established behavior.
- For a new capability or behavior change, create a change under `openspec/changes/<change-name>/` with `proposal.md`, `design.md`, and `tasks.md`.
- Update the capability specification in `openspec/specs/` when behavior is accepted.
- Validate changes with `openspec validate <change-name> --strict` when the OpenSpec CLI is installed.
- Do not mark validation tasks complete until the relevant Gradle/TestKit and OpenSpec checks have actually run.

## Implementation constraints

- Use Groovy for plugin implementation, build scripts, tests, and consumer DSL examples.
- Do not add Kotlin source files or Kotlin DSL support requirements.
- Keep external process execution inside Gradle task execution actions, not plugin configuration.
- Preserve sequential repository processing and the shared execution/result model.
