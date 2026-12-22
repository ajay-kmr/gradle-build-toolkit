# Design

## Context

The predefined aliases mixed a general feature with one use of it.

## Goals / Non-Goals

**Goals:** a plugin that knows no build tool but Gradle; the same safety for every alias.

**Non-Goals:** aliases with options or arguments; aliases shared by all projects of a build.

## Decisions

- **No presets, not even optional ones.** A documented example is as quick to copy and does not need support.
- **The conventions keep the plugin**, so that the `taskAliases` block is available without applying it.
- **Safety depends on the tasks, not on the name of the alias.** Publishing waits for `check`, and an alias with
  `publish`
  needs something to publish.

## Risks / Trade-offs

- Every project of a multi-project build has to define its aliases → documented.
