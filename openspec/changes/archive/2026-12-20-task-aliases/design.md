# Design

## Context

Gradle has no aliases. A task that depends on others comes close, but it neither orders them nor passes on options.

## Goals / Non-Goals

**Goals:** aliases that show up in `tasks` and work with the configuration cache; safe defaults for Maven users.

**Non-Goals:** passing options to the aliased tasks; Maven goals with a colon; aliases shared by all projects of a
build.

## Decisions

- **Aliases are tasks with dependencies.** Alternative: rewriting the command line, which hides what runs.
- **`install` runs `build`**, as requested. It does not publish to the local Maven repository; consumers can replace it.
- **`package` and `deploy` include the tests**, as in Maven. Gradle's `assemble` and `publish` alone do not.
- **Publishing waits for `check`.** In an experiment, `build` and `publish` in one alias published a JAR although a test
  failed.
- **`clean` with other tasks is an error.** In an experiment, Gradle ran it last and deleted the output.
- **`deploy` fails if `publish` has no dependencies.** That covers missing repositories and publications, but accepts
  uploads of other plugins, such as Helm charts. It is checked before any task runs.
- **Predefined aliases give way silently, own aliases fail**, if a task of that name exists. Nobody asked for the
  former.

## Risks / Trade-offs

- `publish` still succeeds without a repository → documented. Only `deploy` fails, because it is ours.
- With `--continue`, publishing also happens after a failed test → documented.
