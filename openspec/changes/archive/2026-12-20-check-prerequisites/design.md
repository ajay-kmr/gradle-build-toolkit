# Design

## Context

Each plugin reacted only to the plugin, file or rule it needs, and stayed silent without it.

## Goals / Non-Goals

**Goals:** fail with a message that names what is missing.

**Non-Goals:** checking more than the latest commit message.

## Decisions

- **Signing fails during configuration.** No signing task exists to fail later. It is off by default, so only projects
  that
  enable it are affected.
- **The others fail in their tasks**, so that `help` and unrelated tasks still work.
- **`properties-validator` without rules and files still passes**, because nothing was asked of it.

## Risks / Trade-offs

- Setting a license header for all projects fails in those without Java → the message says to leave the plugin out
  there.
